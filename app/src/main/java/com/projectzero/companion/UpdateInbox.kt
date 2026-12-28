package com.projectzero.companion

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import java.security.MessageDigest

/** Opt-in read-only local folder. No network, no background upload, no arbitrary file execution. */
class UpdateInbox(private val context:Context) {
    private val prefs=context.getSharedPreferences("zero-update-inbox",Context.MODE_PRIVATE)
    val folder:Uri? get()=prefs.getString("tree",null)?.let(Uri::parse)
    fun set(uri:Uri){
        prefs.edit().clear().putString("tree",uri.toString()).apply()
    }
    fun clear(){prefs.edit().clear().apply()}
    data class Result(val added:Int,val duplicate:Int,val failed:Int)
    fun scan(archive:Archive):Result {
        val tree=folder?:return Result(0,0,0)
        val resolver=context.contentResolver
        val children=DocumentsContract.buildChildDocumentsUriUsingTree(tree,DocumentsContract.getTreeDocumentId(tree))
        val files=mutableListOf<Pair<String,String>>()
        resolver.query(children,arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID,DocumentsContract.Document.COLUMN_DISPLAY_NAME),null,null,null)?.use{c->
            while(c.moveToNext()){
                val name=c.getString(1)?:continue
                if(name.startsWith("Project_ZERO_Memory_Update_")&&name.endsWith(".json"))files.add(c.getString(0) to name)
            }
        }?:error("Folder unavailable")
        var added=0;var duplicates=0;var failed=0
        for((id,_) in files.sortedBy{it.second}.takeLast(100)){
            try {
                val doc=DocumentsContract.buildDocumentUriUsingTree(tree,id)
                val bytes=resolver.openInputStream(doc)?.use{MemoryTransfer.readLimited(it)}?:error("File unavailable")
                val digest=MessageDigest.getInstance("SHA-256").digest(bytes).joinToString(""){"%02x".format(it)}
                if(prefs.getBoolean("done-$digest",false))continue
                val batch=MemoryTransfer.parse(bytes,false)
                require(batch.patch)
                val result=archive.merge(batch)
                added+=result.first;duplicates+=result.second
                prefs.edit().putBoolean("done-$digest",true).apply()
            }catch(_:Exception){failed++}
        }
        return Result(added,duplicates,failed)
    }
}
