package com.example.heritagequest

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.graphics.Color
import android.graphics.BitmapFactory
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.inputmethod.InputMethodManager
import android.content.Context
import android.net.Uri
import android.speech.tts.TextToSpeech
import android.text.InputType
import android.view.Gravity
import android.view.ScaleGestureDetector
import android.view.MotionEvent
import android.view.View
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.widget.*
import androidx.webkit.WebViewAssetLoader
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID
import java.io.ByteArrayInputStream

class MainActivity : Activity() {
    data class Artifact(val id:String,val name:String,val category:String,val period:String,val history:String,val image:String,val source:String,val license:String) {
        fun fields()=mapOf("name" to name,"category" to category,"period" to period,"history" to history,"image" to image,"source" to source,"license" to license)
    }
    private val green=Color.rgb(24,60,48)
    private val ink=Color.rgb(30,41,35)
    private val cream=Color.rgb(246,243,234)
    private val muted=Color.rgb(91,107,97)
    private var authBusy=false
    private lateinit var root:LinearLayout
    private lateinit var body:LinearLayout
    private var web:WebView?=null
    private var tts:TextToSpeech?=null
    private var voiceReady=false
    private var auth:FirebaseAuth?=null
    private var db:FirebaseFirestore?=null
    private var admin=false
    private var screen="home"
    private val catalog=linkedMapOf<String,Artifact>()
    private val bundled=linkedMapOf<String,Artifact>()
    private val thumbnails=object: android.util.LruCache<String,android.graphics.Bitmap>(12*1024*1024){
        override fun sizeOf(key:String,value:android.graphics.Bitmap)=value.allocationByteCount
    }
    private var adminBusy=false
    private var localAccount: LocalAccounts.Account? = null
    private val localWorker = java.util.concurrent.Executors.newSingleThreadExecutor()
    private val localAccounts by lazy {
        val storage = getSharedPreferences("demo_accounts", MODE_PRIVATE)
        LocalAccounts(object: LocalAccounts.Store {
            override fun get(key:String) = storage.getString(key,null)
            override fun put(values:Map<String,String>):Boolean {
                val editor=storage.edit(); values.forEach{(k,v)->editor.putString(k,v)};return editor.commit()
            }
        })
    }
    private fun loadLocalCatalog(){
        catalog.clear();catalog.putAll(bundled);thumbnails.evictAll()
        val entries=runCatching{JSONObject(prefs.getString("demo_artifacts","{}") ?: "{}")}.getOrElse{JSONObject()}
        for(id in entries.keys()){val j=entries.optJSONObject(id)?:continue;val a=record(id){j.optString(it)};if(a.name.isNotBlank())catalog[id]=a}
    }
    private val prefs by lazy { getSharedPreferences("heritage",MODE_PRIVATE) }
    private fun uid()=auth?.currentUser?.uid ?: localAccount?.id?.let{"local_$it"} ?: "guest"
    private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()
    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main); root=findViewById(R.id.root)
        val data=JSONArray(assets.open("catalog.json").bufferedReader().use{it.readText()})
        for(i in 0 until data.length()) { val j=data.getJSONObject(i); val a=record(j.getString("id")){j.optString(it)}; catalog[a.id]=a;bundled[a.id]=a }
        if(FirebaseApp.getApps(this).isNotEmpty()){auth=FirebaseAuth.getInstance();db=FirebaseFirestore.getInstance()}
        tts=TextToSpeech(this){ status -> if(status==TextToSpeech.SUCCESS){val result=tts?.setLanguage(Locale.ENGLISH); voiceReady=result!=null && result>=0} }
        if(auth==null){localAccount=localAccounts.current();admin=localAccount?.admin==true;loadLocalCatalog()}
        if(uid()=="guest")login() else home(); refresh()
    }
    private fun record(id:String,get:(String)->String)=Artifact(id,get("name"),get("category"),get("period"),get("history"),get("image"),get("source"),get("license"))
    private fun toast(s:String)=Toast.makeText(this,s,Toast.LENGTH_LONG).show()
    private fun rounded(color:Int, radius:Int=14, outline:Int?=null)=GradientDrawable().apply {
        setColor(color); cornerRadius=dp(radius).toFloat()
        if(outline!=null)setStroke(dp(1),outline)
    }
    private fun refresh(){
        val owner=auth?.currentUser?.uid ?: return
        db?.collection("artifacts")?.get()?.addOnSuccessListener { result ->
            if(uid()!=owner||isFinishing||isDestroyed)return@addOnSuccessListener
            catalog.clear();catalog.putAll(bundled);thumbnails.evictAll()
            for(doc in result.documents){ val a=record(doc.id){doc.getString(it)?:""}; if(a.name.isNotBlank())catalog[a.id]=a }
            if(screen=="home")home()
        }?.addOnFailureListener{ toast("Catalog sync unavailable; bundled content remains usable.") }
        db?.collection("admins")?.document(owner)?.get(com.google.firebase.firestore.Source.SERVER)?.addOnSuccessListener{ if(uid()==owner&&!isFinishing&&!isDestroyed){ admin=it.exists(); if(screen=="home")home() } }?.addOnFailureListener{ if(uid()==owner){admin=false;if(screen=="home"&&!isFinishing&&!isDestroyed)home()} }
    }
    private fun stopAudio(){tts?.stop()}
    private fun disposeTour(){ web?.let{(it.parent as? android.view.ViewGroup)?.removeView(it);it.stopLoading();it.destroy()};web=null }
    private fun page(title:String,key:String,scroll:Boolean=true){
        stopAudio();disposeTour();screen=key;root.removeAllViews()
        val heading=TextView(this).apply{text=title;textSize=23f;setTextColor(Color.WHITE);setBackgroundColor(green);setPadding(dp(20),dp(18),dp(20),dp(18));typeface=Typeface.create("sans-serif-medium",Typeface.NORMAL);gravity=Gravity.CENTER_VERTICAL;accessibilityHeadingIfPossible()}
        root.addView(heading)
        if(key!="home") {
            val back=Button(this).apply {
                text=if(key=="login") "Continue as guest" else "← Home"
                isAllCaps=false;setTextColor(green);background=rounded(cream,0);minHeight=dp(48)
                setOnClickListener{if(!authBusy)home()}
            }; root.addView(back)
        }
        body=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(16),dp(12),dp(16),dp(20))}
        if(scroll){ val s=ScrollView(this);s.addView(body);root.addView(s,LinearLayout.LayoutParams(-1,0,1f)) } else root.addView(body,LinearLayout.LayoutParams(-1,0,1f))
    }
    private fun TextView.accessibilityHeadingIfPossible(){if(android.os.Build.VERSION.SDK_INT>=28)isAccessibilityHeading=true}
    private fun text(s:String,size:Float=16f,parent:LinearLayout=body):TextView=TextView(this).apply {
        text=s;textSize=size;setTextColor(ink);setPadding(0,dp(8),0,dp(8));parent.addView(this)
        if(size>=22f)typeface=Typeface.create("sans-serif-medium",Typeface.NORMAL)
    }
    private fun button(s:String,parent:LinearLayout=body,action:()->Unit):Button=Button(this).apply {
        text=s;isAllCaps=false;textSize=16f;minHeight=dp(52);setTextColor(Color.WHITE)
        background=rounded(green);setPadding(dp(16),dp(12),dp(16),dp(12))
        setOnClickListener{action()}
        parent.addView(this,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(9)})
    }
    private fun field(label:String,initial:String="",secret:Boolean=false):EditText {
        text(label,14f)
        return EditText(this).apply {
            setText(initial);hint=label;contentDescription=label;setTextColor(ink);setHintTextColor(muted)
            setPadding(dp(14),dp(12),dp(14),dp(12));background=rounded(Color.WHITE,12,Color.rgb(210,218,210))
            minHeight=dp(52);if(secret)inputType=InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            body.addView(this,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(8)})
        }
    }
    private fun home(){
        page("HeritageQuest","home")
        text("Discover history.",30f);text("Explore cultural treasures and put your knowledge to the test.")
        text(if(uid()=="guest")"Guest access" else "Signed in as ${auth?.currentUser?.email ?: localAccount?.email}",14f)
        if(auth==null)text("Device-only demo mode. Accounts and admin edits stay on this device; the first registered local account is the demo administrator.",14f)
        if(uid()=="guest"){button("Sign in"){login()};button("Create an account"){login(true)}}
        text("Explore",22f)
        button("Museum collections"){browse()};button("My bookmarks"){browse(true)}
        button("360° Google Street View"){startActivity(android.content.Intent(this,StreetViewActivity::class.java))};button("Offline panoramic tour"){tour()}
        text("Learn",22f);button("Take a quiz"){quiz()};button("Learning progress"){progress()}
        if(uid()!="guest")button("Sign out"){if(auth==null&&!localAccounts.logout()){toast("Could not sign out. Try again.");return@button};auth?.signOut();localAccount=null;admin=false;if(auth==null)loadLocalCatalog() else {catalog.clear();catalog.putAll(bundled);thumbnails.evictAll()};home()}
        if(admin)button("Admin: add or update artifacts"){manage()}
        button("Credits & accessibility"){credits()}
    }
    private fun login(register:Boolean=false){
        page(if(register)"Create account" else "Welcome back","login")
        text(if(register)"Join HeritageQuest" else "Sign in to HeritageQuest",26f)
        text(if(register)"Create your account to keep your own learning history." else "Continue your museum journey.")
        val a=auth
        if(a==null)text("Local demonstration account only. Use a new password, not your university password.",14f)
        val email=field("Email address");email.inputType=InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS;email.setSingleLine(true)
        val password=field("Password (6+ characters)",secret=true);password.maxLines=1
        val confirmation=if(register)field("Confirm password",secret=true).apply{maxLines=1} else null
        val status=text("",14f)
        val submit=button(if(register)"Create account" else "Sign in"){}
        val alternate=button(if(register)"Already have an account? Sign in" else "New here? Register"){if(!authBusy)login(!register)}
        if(!register&&a!=null)button("Reset password"){
            val e=email.text.toString().trim()
            if(authBusy)return@button
            if(!MilestoneLogic.validEmail(e)){status.text="Enter your email address first.";return@button}
            a.sendPasswordResetEmail(e).addOnCompleteListener { if(!isDestroyed&&!isFinishing)status.text=if(it.isSuccessful)"If the account exists, check your email." else "Unable to request reset. Check connection and try again." }
        }
        submit.setOnClickListener {
            if(authBusy)return@setOnClickListener
            val e=email.text.toString().trim();val pw=password.text.toString()
            val error=MilestoneLogic.authError(e,pw,confirmation?.text?.toString())
            if(error!=null){status.text=error;return@setOnClickListener}
            authBusy=true;submit.isEnabled=false;alternate.isEnabled=false;status.text=if(a==null)"Checking local account…" else "Connecting securely…"
            (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).hideSoftInputFromWindow(password.windowToken,0)
            if(a==null){
                val confirm=confirmation?.text?.toString().orEmpty()
                localWorker.execute {
                    val result=runCatching{if(register)localAccounts.register(e,pw,confirm) else localAccounts.login(e,pw)}.getOrElse{LocalAccounts.Result(error="Local account operation failed.")}
                    runOnUiThread {
                        authBusy=false
                        if(!isDestroyed&&!isFinishing){
                            submit.isEnabled=true;alternate.isEnabled=true
                            if(result.account!=null){localAccount=result.account;admin=result.account.admin;loadLocalCatalog();home()}
                            else status.text=result.error ?: "Could not sign in."
                        }
                    }
                }
                return@setOnClickListener
            }
            val task=if(register)a.createUserWithEmailAndPassword(e,pw) else a.signInWithEmailAndPassword(e,pw)
            task.addOnCompleteListener { result ->
                authBusy=false
                if(isFinishing||isDestroyed)return@addOnCompleteListener
                submit.isEnabled=true;alternate.isEnabled=true
                if(result.isSuccessful){admin=false;home();refresh()}
                else status.text=result.exception?.localizedMessage ?: "Authentication failed. Please try again."
            }
        }
    }
    private fun saved()=prefs.getStringSet("bookmarks_${uid()}",emptySet())?.toSet() ?: emptySet()
    private fun browse(onlySaved:Boolean=false){
        page(if(onlySaved)"My bookmarks" else "Collections","catalog")
        val query=field("Search name or category")
        val categories=listOf("All categories")+catalog.values.map{it.category}.distinct().sorted()
        val spinner=Spinner(this);spinner.adapter=ArrayAdapter(this,android.R.layout.simple_spinner_dropdown_item,categories);body.addView(spinner)
        val results=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL};body.addView(results)
        fun render(){results.removeAllViews();val q=query.text.toString().trim();val category=spinner.selectedItem?.toString()?:"All categories";val marks=if(onlySaved)saved() else emptySet();val list=catalog.values.filter{(!onlySaved||it.id in marks)&&MilestoneLogic.matches(it.name,it.category,q,category.takeUnless{it=="All categories"})};text("${list.size} artifacts",14f,results);if(list.isEmpty())text("No matching artifacts.",parent=results);list.forEach{a->artifactCard(a,results,onlySaved)}}
        query.addTextChangedListener(object:android.text.TextWatcher{override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){};override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){render()};override fun afterTextChanged(s:android.text.Editable?){}})
        spinner.onItemSelectedListener=object:android.widget.AdapterView.OnItemSelectedListener{override fun onItemSelected(p:AdapterView<*>?,v:View?,position:Int,id:Long){render()};override fun onNothingSelected(p:AdapterView<*>?){}};render()
    }
    private fun artifactBitmap(a:Artifact,thumbnail:Boolean=false):android.graphics.Bitmap?=runCatching {
        if(!MilestoneLogic.validImage(a.image)||a.image.isBlank())return@runCatching null
        if(thumbnail)thumbnails.get(a.image)?.let{return@runCatching it}
        val bounds=BitmapFactory.Options().apply{inJustDecodeBounds=true}
        assets.open(a.image).use{BitmapFactory.decodeStream(it,null,bounds)}
        if(bounds.outWidth<=0||bounds.outHeight<=0)return@runCatching null
        val sample=MilestoneLogic.sampleSize(bounds.outWidth,bounds.outHeight,if(thumbnail)480 else 2048)
        val bitmap=assets.open(a.image).use{BitmapFactory.decodeStream(it,null,BitmapFactory.Options().apply{inSampleSize=sample})}
        if(thumbnail&&bitmap!=null)thumbnails.put(a.image,bitmap)
        bitmap
    }.getOrNull()
    private fun artifactCard(a:Artifact,parent:LinearLayout,onlySaved:Boolean){
        val card=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL;background=rounded(Color.WHITE,16,Color.rgb(220,224,216));setPadding(dp(12),dp(12),dp(12),dp(12))
        }
        parent.addView(card,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(12)})
        artifactBitmap(a,true)?.let{bitmap->
            val image=ImageView(this).apply{setImageBitmap(bitmap);scaleType=ImageView.ScaleType.FIT_CENTER;contentDescription=a.name}
            card.addView(image,LinearLayout.LayoutParams(-1,dp(130)))
        }
        text(a.category,13f,card);text(a.name,22f,card);text(a.period,14f,card)
        button("View artifact",card){detail(a.id,fromBookmarks=onlySaved)}
    }
    private fun detail(id:String,fromTour:Boolean=false,fromBookmarks:Boolean=false){
        val a=catalog[id] ?: run{toast("Unknown artifact");return};page(a.name,"detail")
        val bitmap=artifactBitmap(a)
        if(bitmap!=null){val frame=FrameLayout(this).apply{clipChildren=true;clipToPadding=true;background=rounded(Color.WHITE)};val image=ImageView(this).apply{setImageBitmap(bitmap);scaleType=ImageView.ScaleType.FIT_CENTER;contentDescription="Image of ${a.name}; pinch to zoom"};frame.addView(image,FrameLayout.LayoutParams(-1,-1));body.addView(frame,LinearLayout.LayoutParams(-1,dp(250)));var scale=1f;val detector=ScaleGestureDetector(this,object:ScaleGestureDetector.SimpleOnScaleGestureListener(){override fun onScale(d:ScaleGestureDetector):Boolean{scale=(scale*d.scaleFactor).coerceIn(1f,4f);image.scaleX=scale;image.scaleY=scale;return true}});image.setOnTouchListener{_,ev->detector.onTouchEvent(ev);image.parent.requestDisallowInterceptTouchEvent(ev.pointerCount>1);true};button("Zoom +"){scale=(scale+0.5f).coerceAtMost(4f);image.scaleX=scale;image.scaleY=scale};button("Zoom −"){scale=(scale-0.5f).coerceAtLeast(1f);image.scaleX=scale;image.scaleY=scale};button("Reset zoom"){scale=1f;image.scaleX=scale;image.scaleY=scale}} else text("Image not bundled yet. Run the resource setup script or choose an available asset.")
        text(a.category);text(a.period);text(a.history,18f)
        button("Listen to history"){if(voiceReady)tts?.speak(a.history,TextToSpeech.QUEUE_FLUSH,null,a.id) else toast("English TTS unavailable. Install an English voice in device settings.")};button("Stop audio"){stopAudio()}
        val mark=button(if(id in saved())"Remove bookmark" else "Bookmark"){};mark.setOnClickListener{val set=MilestoneLogic.toggleBookmark(saved(),id);prefs.edit().putStringSet("bookmarks_${uid()}",set).apply();mark.text=if(id in set)"Remove bookmark" else "Bookmark"}
        text("Source: ${a.source}\n${a.license}",13f);if(fromTour)button("Return to virtual museum"){tour()} else button(if(fromBookmarks)"Back to bookmarks" else "Back to collections"){browse(fromBookmarks)}
    }
    private fun tour(){
        page("Offline panoramic tour","tour",false);text("Local panorama preview (not Google Street View). Drag to look around • pinch to zoom.",14f)
        if(!runCatching{assets.open("tour/vendor/pannellum.js").close();assets.open("tour/panoramas/view1.jpg").close();true}.getOrDefault(false)){text("Offline panorama resources are missing. Run setup-assets.ps1 and rebuild.");button("Google Street View instead"){startActivity(android.content.Intent(this,StreetViewActivity::class.java))};button("Browse artifacts"){browse()};return}
        val w=WebView(this);web=w;body.addView(w,LinearLayout.LayoutParams(-1,0,1f));button("Accessible artifact list"){browse()}
        val host="appassets.androidplatform.net";val loader=WebViewAssetLoader.Builder().addPathHandler("/assets/",WebViewAssetLoader.AssetsPathHandler(this)).build()
        fun trusted(u:Uri)=u.scheme=="https"&&u.host==host&&(u.port==-1||u.port==443)&&u.path?.startsWith("/assets/tour/")==true
        w.settings.apply{javaScriptEnabled=true;allowFileAccess=false;allowContentAccess=false;mixedContentMode=WebSettings.MIXED_CONTENT_NEVER_ALLOW}
        w.webViewClient=object:WebViewClient(){override fun shouldOverrideUrlLoading(view:WebView,r:WebResourceRequest)=!trusted(r.url);override fun shouldInterceptRequest(view:WebView,r:WebResourceRequest):WebResourceResponse?=if(trusted(r.url))loader.shouldInterceptRequest(r.url) ?: WebResourceResponse("text/plain","UTF-8",404,"Not found",emptyMap(),ByteArrayInputStream(byteArrayOf())) else WebResourceResponse("text/plain","UTF-8",403,"Forbidden",emptyMap(),ByteArrayInputStream(byteArrayOf()))}
        if(WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)){WebViewCompat.addWebMessageListener(w,"HeritageNative",setOf("https://$host")){_,message,_,mainFrame,_->if(mainFrame){val id=message.data.orEmpty();if(catalog.containsKey(id))runOnUiThread{detail(id,true)}}}}else toast("Update Android System WebView to enable native artifact links. Use accessible artifact list meanwhile.")
        w.loadUrl("https://$host/assets/tour/index.html")
    }
    data class Q(val prompt:String,val options:List<String>,val answer:Int)
    private val questions=listOf(Q("Where is the Tumanyan House-Museum?",listOf("Dsegh, Armenia","Tokyo, Japan","Athens, Greece"),0),Q("Who created Under the Wave off Kanagawa?",listOf("Andokides","Katsushika Hokusai","Hovhannes Tumanyan"),1),Q("What is the material of the Greek amphora?",listOf("Glass","Marble","Terracotta"),2),Q("In which year was the house museum established?",listOf("1830","1939","2001"),1))
    private fun quiz(index:Int=0,score:Int=0){
        page("Museum quiz","quiz");if(index>=questions.size){val key="attempts_${uid()}";val entries=runCatching{JSONArray(prefs.getString(key,"[]")?:"[]")}.getOrElse{JSONArray()};while(entries.length()>=200)entries.remove(0);entries.put(JSONObject().put("score",score).put("total",questions.size).put("time",System.currentTimeMillis()));prefs.edit().putString(key,entries.toString()).apply();text("Your score: $score / ${questions.size}",26f);button("View learning progress"){progress()};button("Try again"){quiz()};return}
        val q=questions[index];text("Question ${index+1} / ${questions.size}");text(q.prompt,22f);val group=RadioGroup(this);q.options.forEachIndexed{i,option->group.addView(RadioButton(this).apply{id=View.generateViewId();text=option;tag=i})};body.addView(group);button("Submit answer"){val view=group.findViewById<RadioButton>(group.checkedRadioButtonId);if(view==null){toast("Choose an answer.");return@button};val correct=MilestoneLogic.correctAnswer(view.tag as Int,q.answer,q.options.size);AlertDialog.Builder(this).setMessage(if(correct)"Correct!" else "Correct answer: ${q.options[q.answer]}").setCancelable(false).setPositiveButton("Continue"){_,_->quiz(index+1,score+if(correct)1 else 0)}.show()}
    }
    private fun progress(){page("Learning progress","progress");val data=runCatching{JSONArray(prefs.getString("attempts_${uid()}","[]")?:"[]")}.getOrElse{JSONArray()};text("Completed quizzes: ${data.length()}",22f);var sum=0;var total=0;for(i in 0 until data.length()){val x=data.getJSONObject(i);sum+=x.getInt("score");total+=x.getInt("total")};text("Overall accuracy: ${if(total==0)0 else MilestoneLogic.accuracy(sum,total)}%");for(i in data.length()-1 downTo 0){val x=data.getJSONObject(i);text("${java.text.DateFormat.getDateTimeInstance().format(java.util.Date(x.getLong("time")))} — ${x.getInt("score")}/${x.getInt("total")}")};text("Progress is stored on this device per account.",13f)}
    private fun manage(){if(!admin){home();return};page("Manage artifacts","admin");button("Add artifact"){edit(null)};catalog.values.forEach{a->button("Edit ${a.name}"){edit(a)}}}
    private fun edit(a:Artifact?){if(!admin)return;page("${if(a==null)"Add" else "Update"} artifact","admin");val name=field("Name",a?.name.orEmpty());val cat=field("Category",a?.category.orEmpty());val period=field("Period",a?.period.orEmpty());val hist=field("History",a?.history.orEmpty());val image=field("Bundled image path (optional)",a?.image.orEmpty());val source=field("Source HTTPS URL",a?.source.orEmpty());val license=field("License and attribution",a?.license.orEmpty());button("Save changes"){val item=Artifact(a?.id?:UUID.randomUUID().toString(),name.text.toString().trim(),cat.text.toString().trim(),period.text.toString(),hist.text.toString().trim(),image.text.toString().trim(),source.text.toString().trim(),license.text.toString().trim());if(adminBusy)return@button;val error=MilestoneLogic.artifactError(item.name,item.category,item.period,item.history,item.image,item.source,item.license);if(error!=null){toast(error);return@button};if(item.image.isNotBlank()&&artifactBitmap(item,true)==null){toast("Bundled image does not exist. Choose an existing image or leave it blank.");return@button};if(auth==null){
            if(localAccount?.admin!=true){toast("Administrator access required.");return@button}
            val entries=runCatching{JSONObject(prefs.getString("demo_artifacts","{}")?:"{}")}.getOrElse{JSONObject()}
            entries.put(item.id,JSONObject(item.fields()))
            if(prefs.edit().putString("demo_artifacts",entries.toString()).commit()){loadLocalCatalog();toast("Saved on this device");manage()}else toast("Could not save artifact.")
            return@button
        };val owner=uid();adminBusy=true;db?.collection("artifacts")?.document(item.id)?.set(item.fields())?.addOnSuccessListener{adminBusy=false;if(uid()==owner&&!isFinishing&&!isDestroyed){catalog[item.id]=item;toast("Saved to Firebase");if(screen=="admin")manage()}}?.addOnFailureListener{adminBusy=false;if(uid()==owner&&!isDestroyed)toast("Save denied or failed. Check your permissions and connection.")}}}
    private fun credits(){page("Credits & accessibility","credits");text("Panoramas: Aleksey Chalabyan (Xelgen), CC BY-SA 4.0. Resized images retain the same license. Source URLs appear in Doc/Resources.md and artifact records.\nhttps://creativecommons.org/licenses/by-sa/4.0/\n\nPannellum: MIT license; see tour/vendor after optional resource setup.\n\nGoogle Street View: Google-hosted imagery; Google attribution remains visible in the viewer.\n\nAdditional digital collection: The Metropolitan Museum of Art Open Access (images downloaded only when public domain).\n\nUse Collections as a non-visual alternative to the 360° tour. Audio is optional; text is always available. This is an educational prototype, not an official museum application. Viewpoint order is illustrative, not a surveyed physical path.")}
    override fun onPause(){stopAudio();super.onPause()}
    override fun onDestroy(){localWorker.shutdown();disposeTour();tts?.shutdown();thumbnails.evictAll();super.onDestroy()}
    @Deprecated("Deprecated in Java") override fun onBackPressed(){if(authBusy)return;if(screen=="home")super.onBackPressed() else home()}
}
