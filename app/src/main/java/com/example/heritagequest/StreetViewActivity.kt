package com.example.heritagequest

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.*
import android.view.View
import android.graphics.Color
import android.content.pm.PackageManager
import com.google.android.gms.maps.StreetViewPanoramaView
import com.google.android.gms.maps.StreetViewPanorama
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.common.ConnectionResult

/** Displays Google-hosted imagery, never claims an outdoor panorama is a museum interior. */
class StreetViewActivity : Activity() {
    private var view:StreetViewPanoramaView?=null
    private var panorama:StreetViewPanorama?=null
    private val handler=Handler(Looper.getMainLooper())
    private lateinit var status:TextView
    private var requestPending=false
    private val timeout=Runnable{requestPending=false;status.text="No panorama response yet. Check internet, Maps key and billing, then retry."}
    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        val root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(20,16,20,16);setBackgroundColor(Color.rgb(246,243,234))}
        setContentView(root)
        fun label(s:String)=TextView(this).apply{text=s;textSize=16f;setTextColor(Color.rgb(24,60,48));root.addView(this)}
        fun action(s:String,run:()->Unit)=Button(this).apply{text=s;isAllCaps=false;root.addView(this);setOnClickListener{run()}}
        action("← Return to HeritageQuest"){finish()}
        label("Interactive 360° · Google Street View")
        label("Enter a verified museum panorama ID, or search near coordinates. Nearby imagery may be outdoors. Drag, zoom and follow Google's arrows.")
        val meta=packageManager.getApplicationInfo(packageName,PackageManager.GET_META_DATA).metaData
        val key=meta?.getString("com.google.android.geo.API_KEY").orEmpty()
        fun openMaps(){
            val url=android.net.Uri.parse("https://www.google.com/maps/@?api=1&map_action=pano&viewpoint=40.7794%2C-73.9631")
            try{startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW,url))}
            catch(e:android.content.ActivityNotFoundException){label("No compatible browser or Google Maps app installed.")}
        }
        action("Open museum area in Google Maps (external)"){openMaps()}
        if(key.isBlank()||key=="NOT_CONFIGURED"){label("No API key: use the external Google Maps viewer above. Indoor availability is not confirmed. In-app Street View requires a configured Maps SDK key.");return}
        if(GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(this)!=ConnectionResult.SUCCESS){label("Google Play services unavailable. Use a supported phone or Google Play emulator.");return}
        val input=EditText(this).apply{hint="Panorama ID (preferred for indoor views)";setSingleLine(true);root.addView(this)}
        val lat=EditText(this).apply{hint="Latitude";setSingleLine(true);root.addView(this)}
        val lon=EditText(this).apply{hint="Longitude";setSingleLine(true);root.addView(this)}
        val saved=getSharedPreferences("tour_selection",MODE_PRIVATE)
        input.setText(saved.getString("pano",""));lat.setText(saved.getString("lat","40.7794"));lon.setText(saved.getString("lon","-73.9631"))
        action("Use The Met museum location"){input.setText("");lat.setText("40.7794");lon.setText("-73.9631")}
        status=label("Initializing Google Street View…")
        val load=action("Load panorama"){
            val p=panorama ?: run{status.text="Street View is not ready. Check Google Play services and try again.";return@action}
            val id=input.text.toString().trim();val coords=MilestoneLogic.coordinates(lat.text.toString(),lon.text.toString())
            if(id.isNotEmpty() && (id.length>256||id.any{it.isWhitespace()})){status.text="Enter a valid panorama ID without spaces.";return@action}
            if(id.isEmpty()&&coords==null){status.text="Enter a panorama ID or valid latitude and longitude.";return@action}
            saved.edit().putString("pano",id).putString("lat",lat.text.toString()).putString("lon",lon.text.toString()).apply()
            requestPending=true;status.text="Loading imagery…";handler.removeCallbacks(timeout);handler.postDelayed(timeout,20000)
            if(id.isNotEmpty())p.setPosition(id) else coords?.let{p.setPosition(LatLng(it.first,it.second),50)}
        }
        val sv=StreetViewPanoramaView(this);view=sv;root.addView(sv,LinearLayout.LayoutParams(-1,0,1f));sv.onCreate(savedInstanceState?.getBundle("panorama_state"))
        sv.getStreetViewPanoramaAsync{p->
            if(isFinishing||isDestroyed)return@getStreetViewPanoramaAsync
            panorama=p;p.isPanningGesturesEnabled=true;p.isZoomGesturesEnabled=true;p.isUserNavigationEnabled=true;p.isStreetNamesEnabled=true
            p.setOnStreetViewPanoramaChangeListener{location->
                if(location!=null){handler.removeCallbacks(timeout);requestPending=false;status.text="Imagery available • use arrows where provided. Interior not automatically verified."}
                else if(requestPending){handler.removeCallbacks(timeout);requestPending=false;status.text="No imagery at that viewpoint. Try another verified panorama ID or location."}
            }
            status.text="Ready. Enter a museum viewpoint and tap Load panorama."
            // Do not make a billable panorama request until the user taps Load.
        }
    }
    override fun onStart(){super.onStart();view?.onStart()}
    override fun onResume(){super.onResume();view?.onResume()}
    override fun onPause(){view?.onPause();super.onPause()}
    override fun onStop(){view?.onStop();super.onStop()}
    override fun onLowMemory(){super.onLowMemory();view?.onLowMemory()}
    override fun onSaveInstanceState(outState:Bundle){super.onSaveInstanceState(outState);val b=Bundle();view?.onSaveInstanceState(b);outState.putBundle("panorama_state",b)}
    override fun onDestroy(){handler.removeCallbacksAndMessages(null);panorama?.setOnStreetViewPanoramaChangeListener(null);view?.onDestroy();view=null;panorama=null;super.onDestroy()}
}
