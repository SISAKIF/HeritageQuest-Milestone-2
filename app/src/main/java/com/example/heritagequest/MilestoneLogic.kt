package com.example.heritagequest

/** Pure functions shared by the UI and the JVM smoke tests. */
object MilestoneLogic {
    fun validEmail(email:String)=Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$").matches(email.trim())

    fun authError(email: String, password: String, confirmation: String? = null): String? {
        if (!validEmail(email)) return "Enter a valid email address."
        if (password.length < 6) return "Password must contain at least 6 characters."
        if (confirmation != null && password != confirmation) return "Passwords do not match."
        return null
    }

    fun matches(name: String, category: String, query: String, selectedCategory: String?): Boolean {
        val q = query.trim()
        return (selectedCategory == null || category == selectedCategory) &&
            (name.contains(q, ignoreCase = true) || category.contains(q, ignoreCase = true))
    }

    fun toggleBookmark(current: Set<String>, id: String): Set<String> =
        if (id in current) current - id else current + id

    fun validImage(path:String)=path.isEmpty() || Regex("(artifacts|tour/panoramas)/[A-Za-z0-9_-]+[.]jpg").matches(path)
    fun artifactError(name:String,category:String,period:String,history:String,image:String,source:String,license:String):String? {
        if(name.isBlank()||name.length>200||category.isBlank()||category.length>200||period.length>200||history.isBlank()||history.length>12000||license.isBlank()||license.length>1500)return "Check required fields and length limits."
        if(!validImage(image)||image.length>250)return "Use an existing bundled JPG path or leave it blank."
        val uri=runCatching{java.net.URI(source)}.getOrNull()
        if(source.length>1000||uri?.scheme!="https"||uri.host.isNullOrBlank()||uri.userInfo!=null)return "Enter a valid HTTPS source URL."
        return null
    }
    fun sampleSize(width:Int,height:Int,maxSide:Int):Int {
        require(width>0&&height>0&&maxSide>0)
        var sample=1
        while(maxOf(width,height).toLong()>maxSide.toLong()*sample && sample<1073741824)sample*=2
        return sample
    }
    fun coordinates(lat:String,lon:String):Pair<Double,Double>? {
        val a=lat.trim().toDoubleOrNull()?:return null
        val b=lon.trim().toDoubleOrNull()?:return null
        return if(a.isFinite()&&b.isFinite()&&a in -90.0..90.0&&b in -180.0..180.0)a to b else null
    }
    fun correctAnswer(selected:Int,answer:Int,optionCount:Int):Boolean = selected in 0 until optionCount && answer in 0 until optionCount && selected==answer
    fun accuracy(correct:Int,total:Int):Int = if(total<=0)0 else (100L*correct.coerceIn(0,total)/total).toInt()
}
