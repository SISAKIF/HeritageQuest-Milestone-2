package com.example.heritagequest

fun testLocalAccounts(): Int {
    val values=mutableMapOf<String,String>()
    val store=object:LocalAccounts.Store{
        override fun get(key:String)=values[key]
        override fun put(valuesToSave:Map<String,String>):Boolean{values.putAll(valuesToSave);return true}
    }
    val accounts=LocalAccounts(store)
    var count=0
    fun verify(name:String,condition:Boolean){check(condition){name};println("PASS: $name");count++}
    verify("local session initially absent",accounts.current()==null)
    verify("invalid registration rejected",accounts.register("bad","password","password").account==null)
    verify("mismatched confirmation rejected",accounts.register("first@example.org","password","different").account==null)
    val first=accounts.register("First@example.org","example-password","example-password").account
    verify("first local account created as demo admin",first?.admin==true)
    verify("normalized email",first?.email=="first@example.org")
    verify("local session persisted",LocalAccounts(store).current()==first)
    verify("password not stored as plaintext",values.values.none{it.contains("example-password")})
    verify("duplicate email rejected",accounts.register("FIRST@example.org","different","different").account==null)
    verify("logout persists",accounts.logout()&&LocalAccounts(store).current()==null)
    verify("incorrect password rejected",accounts.login("first@example.org","wrong-password").account==null)
    verify("wrong password creates no session",accounts.current()==null)
    verify("correct password restores account",accounts.login(" FIRST@example.org ","example-password").account==first)
    val second=accounts.register("second@example.org","example-password","example-password").account
    verify("second account is not admin",second!=null&&!second.admin)
    verify("account identities isolated",second?.id!=first?.id)
    verify("same passwords use distinct salted hashes",values["account:first@example.org"]?.substringAfterLast(":")!=values["account:second@example.org"]?.substringAfterLast(":"))
    verify("nonexistent account rejected",accounts.login("unknown@example.org","example-password").account==null)
    verify("oversized password rejected",accounts.register("third@example.org","x".repeat(257),"x".repeat(257)).account==null)
    return count
}
