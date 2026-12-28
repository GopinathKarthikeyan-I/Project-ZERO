package com.projectzero.companion

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.text.InputType
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.widget.*
import java.time.Instant
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private lateinit var archive: Archive
    private lateinit var voice: VoiceIO
    private lateinit var root: LinearLayout
    private lateinit var ageView: TextView
    private lateinit var status: TextView
    private lateinit var list: LinearLayout
    private lateinit var scroll: ScrollView
    private lateinit var composer: LinearLayout
    private lateinit var input: EditText
    private lateinit var sendButton: Button
    private lateinit var speakButton: Button
    private lateinit var micButton: Button
    private lateinit var memoryActions: LinearLayout
    private lateinit var voiceMode: CheckBox
    private lateinit var voiceSettings: Button
    private var speechMode=SpeechMode.OFFLINE_TAMIL
    private var recording=false
    private var choosingDocument=false
    private var pendingExportPassword:CharArray?=null
    private val tabs=mutableListOf<Button>()
    private val executor=Executors.newSingleThreadExecutor()
    private var age=-1
    private var selected=4
    private var portraits=emptyList<Event>()
    private lateinit var inbox:UpdateInbox
    private var lastCheck=""
    private val handler=Handler(Looper.getMainLooper())
    private val tick=object:Runnable{
        override fun run(){
            if(!dead&&selected==4&&!busy&&!recording&&!choosingDocument)refresh(true)
            if(!dead)handler.postDelayed(this,60_000)
        }
    }
    private fun date(ts:Long)=DateTimeFormatter.ofPattern("dd MMM yyyy · HH:mm").withZone(ZoneId.of("Asia/Kolkata")).format(Instant.ofEpochMilli(ts))
    private var events=emptyList<Event>()
    private var lastReply=""
    private var busy=false
    private var dead=false
    private val engine=RuleDemo()
    private val ink=Color.rgb(25,49,43)
    private val green=Color.rgb(49,92,81)
    private val pale=Color.rgb(232,240,234)
    private fun dp(n:Int)=(n*resources.displayMetrics.density).toInt()
    private fun bg(c:Int,r:Int=18)=GradientDrawable().apply { setColor(c); cornerRadius=dp(r).toFloat() }
    private fun label(s:String,sp:Float,color:Int=ink)=TextView(this).apply { text=s; textSize=sp; setTextColor(color); setPadding(0,dp(3),0,dp(3)); setLineSpacing(dp(3).toFloat(),1f) }
    private fun button(s:String, action:()->Unit)=Button(this).apply {
        text=s; textSize=14f; isAllCaps=false; setTextColor(Color.WHITE)
        background=bg(green,12); minHeight=dp(44); setPadding(dp(10),0,dp(10),0); setOnClickListener {action()}
    }
    private fun stack()=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL }
    private fun row()=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER_VERTICAL }
    private fun LinearLayout.addGap(n:Int)=addView(View(this@MainActivity),LinearLayout.LayoutParams(1,dp(n)))
    private fun LinearLayout.addWeighted(v:View){
        addView(v,LinearLayout.LayoutParams(0,LinearLayout.LayoutParams.WRAP_CONTENT,1f).apply{marginEnd=dp(4)})
    }
    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        archive=Archive(this)
        inbox=UpdateInbox(this)
        createUi()
        voice=VoiceIO(this,{ message -> runOnUiThread { if(!dead) status.text=message } },
            { active -> runOnUiThread { if(!dead){recording=active;micButton.text=if(active)"நிறுத்து" else "குரல்";sendButton.isEnabled=!busy&&!active} } })
        GrowthWorker.schedule(this)
        refresh(true)
    }
    private fun createUi(){
        root=stack().apply { setPadding(dp(16),dp(14),dp(16),dp(12)); setBackgroundColor(Color.rgb(248,250,247)) }
        root.setOnApplyWindowInsetsListener { v,insets ->
            if(android.os.Build.VERSION.SDK_INT>=30){
                val x=insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.ime())
                v.setPadding(dp(16)+x.left,dp(14)+x.top,dp(16)+x.right,dp(12)+x.bottom)
            }
            insets
        }
        root.addView(label("Project ZERO",30f).apply{setTypeface(null,Typeface.BOLD)})
        root.addView(label("VOICE · GOD · ZERO",12f,green))
        root.addGap(10)
        val hero=stack().apply {background=bg(pale);setPadding(dp(14),dp(12),dp(14),dp(12))}
        ageView=label("வளர்ச்சி நிலை…",22f).apply{setTypeface(null,Typeface.BOLD)}
        hero.addView(ageView)
        hero.addView(label("கற்பனை மனித வளர்ச்சி · Offline rule demo",12f,green))
        hero.addView(label("பிறப்பு நேரம்: திட்டமிட்ட மாதிரி; சரிபார்க்கப்பட்ட பதிவல்ல.",12f))
        root.addView(hero)
        root.addGap(8)
        val tabRow=row()
        listOf("பேச்சு","வளர்ச்சி","கனவு","நினைவு","இப்போது").forEachIndexed {i,t ->
            val b=button(t){selected=i;render();if(i==4)refresh(true)}; b.textSize=11f;b.setPadding(dp(2),0,dp(2),0);tabs.add(b);tabRow.addWeighted(b)
        }
        root.addView(tabRow)
        root.addGap(8)
        list=stack()
        scroll=ScrollView(this).apply {isFillViewport=true;addView(list)}
        root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        composer=stack()
        input=EditText(this).apply{hint="ZEROவிடம் பேசுங்கள்";textSize=17f;minLines=1;maxLines=4;setTextColor(ink);setHintTextColor(Color.DKGRAY)}
        composer.addView(input)
        voiceMode=CheckBox(this).apply {
            text="குரல் உரையாடல் (தானாக அனுப்பு / பதில் கேள்)"
            setTextColor(ink)
            isChecked=false
        }
        composer.addView(voiceMode)
        voiceSettings=button("Voice settings · ${speechMode.display}"){chooseSpeechMode()}.apply{textSize=12f}
        composer.addView(voiceSettings)
        val actions=row()
        micButton=button("குரல்"){if(recording)voice.stopListening() else listen()}
        actions.addWeighted(micButton)
        sendButton=button("அனுப்பு"){send()};actions.addWeighted(sendButton)
        speakButton=button("கேள்"){voice.speak(lastReply)};actions.addWeighted(speakButton)
        composer.addView(actions)
        root.addView(composer)
        memoryActions=row()
        memoryActions.addWeighted(button("நினைவு புதுப்பிப்பு"){chooseImport()})
        memoryActions.addWeighted(button("Backup"){chooseExport()})
        root.addView(memoryActions)
        status=label("Offline demo · not an AI model",12f,green)
        root.addView(status)
        setContentView(root)
        render()
    }
    private fun refresh(scan:Boolean=false){
        if(busy||dead||recording) return
        busy=true
        executor.execute {
            try{
                val a=archive.reconcile(Instant.now())
                var report=""
                if(scan&&inbox.folder!=null){
                    report=try{val r=inbox.scan(archive);"Inbox: ${r.added} புதிய பதிவுகள் · ${r.failed} ஏற்கப்படவில்லை"}
                    catch(_:Exception){"Inbox அணுக முடியவில்லை; folder மீண்டும் தேர்வு செய்யுங்கள்."}
                }
                val e=archive.recent(400)
                val images=archive.recent(12,Kind.PORTRAIT)
                runOnUiThread{if(!dead){age=a;events=e;portraits=images;lastCheck=date(System.currentTimeMillis());busy=false;if(report.isNotBlank())status.text=report;render()}}
            } catch(_:Exception){runOnUiThread{if(!dead){busy=false;status.text="Archive unavailable. Existing records not reset.";render()}}}
        }
    }
    override fun onResume(){super.onResume();if(::archive.isInitialized&&!choosingDocument)refresh(true);handler.removeCallbacks(tick);handler.postDelayed(tick,60_000)}
    private fun openInbox(){
        if(busy)return
        AlertDialog.Builder(this).setTitle("தனிப்பட்ட update folder")
            .setMessage("Project ZERO update JSON கோப்புகள் மட்டும் உள்ள தனிப்பட்ட folder-ஐத் தேர்வு செய்யுங்கள். அதில் வரும் செல்லுபடியாகும் கோப்புகள் ஆப்பைத் திறக்கும்போது, இப்போது tab திறந்திருக்கும் போது ஒவ்வொரு நிமிடமும் சேர்க்கப்படும். நம்பகமான folder மட்டும் தேர்வு செய்யுங்கள். இணையத்திலிருந்து ஆப் தானாகக் கோப்புகளைப் பதிவிறக்காது.")
            .setNegativeButton("Cancel",null).setPositiveButton("Select folder"){_,_->
                choosingDocument=true
                startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply{
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
                },23)
            }.show()
    }
    private fun dashboard(){
        val card=stack().apply{background=bg(Color.WHITE);setPadding(dp(12),dp(12),dp(12),dp(12))}
        card.addView(label("ZERO · இப்போது",21f).apply{setTypeface(null,Typeface.BOLD)})
        val current=portraits.lastOrNull{it.age==age}
        val bitmap=current?.let{Portrait.decode(it.text)}
        if(bitmap!=null){
            card.addView(ImageView(this).apply{setImageBitmap(bitmap);scaleType=ImageView.ScaleType.FIT_CENTER;contentDescription="Fictional ZERO image"},LinearLayout.LayoutParams(-1,dp(210)))
            card.addView(label("கற்பனை உருவப்படம் · ${date(current.timestamp)} IST · படத்தில் உள்ள அளவீடுகள் உண்மையானவை அல்ல.",12f,green))
            card.addView(label(current.text.substringBefore('\n',"Illustration"),11f,green))
        }else{
            card.addView(StageDiagram(this,age).apply{contentDescription="Developmental schematic, fictional age $age"},LinearLayout.LayoutParams(-1,dp(205)))
            card.addView(label("வயதுக்கு ஏற்ற உருவக வரைபடம் · நேரடிப் படம் அல்ல",12f,green))
        }
        card.addView(label(Development.milestone(age),16f))
        card.addGap(6)
        card.addView(label("கனவு: ${Development.dream(age)}",14f))
        card.addView(label("கடைசியாக உள்ளூர் சரிபார்ப்பு: ${lastCheck.ifBlank{"…"}} IST",12f,green))
        val external=events.lastOrNull{it.id.startsWith("remote-")}
        card.addView(label(if(external==null)"ChatGPT பதிவு இன்னும் import செய்யப்படவில்லை." else "கடைசி இறக்குமதி பதிவு: ${date(external.timestamp)} IST",12f,green))
        val r=row()
        r.addWeighted(button("புதுப்பி"){refresh(true)})
        r.addWeighted(button("கோப்பைச் சேர்"){chooseImport()})
        card.addView(r)
        card.addGap(6)
        card.addView(label(if(inbox.folder==null)"Auto-import folder: தேர்வு செய்யப்படவில்லை" else "Auto-import folder: இணைக்கப்பட்டுள்ளது (உள்ளூர் கோப்புகள் மட்டும்)",13f))
        card.addView(button(if(inbox.folder==null)"Update folder தேர்வு" else "Update folder மாற்று"){openInbox()})
        if(inbox.folder!=null)card.addView(button("Folder இணைப்பை நிறுத்து"){
            val old=inbox.folder
            inbox.clear()
            old?.let{try{contentResolver.releasePersistableUriPermission(it,Intent.FLAG_GRANT_READ_URI_PERMISSION)}catch(_:Exception){}}
            render()
        })
        list.addView(card);list.addGap(10)
        list.addView(label("சமீபத்திய பதிவுகள்",19f).apply{setTypeface(null,Typeface.BOLD)})
        for(e in events.filter{it.kind!=Kind.MESSAGE&&it.kind!=Kind.RESPONSE}.takeLast(12).reversed()) {
            val item=stack().apply{background=bg(Color.WHITE,12);setPadding(dp(12),dp(9),dp(12),dp(9))}
            item.addView(label("${e.role} · ${e.kind} · ${date(e.timestamp)} IST",11f,green))
            item.addView(label(e.text,15f));list.addView(item);list.addGap(6)
        }
        if(portraits.isNotEmpty()){
            list.addView(label("உருவப்படப் பதிவுகள்",19f).apply{setTypeface(null,Typeface.BOLD)})
            for(e in portraits.takeLast(6).reversed()){
                val b=Portrait.decode(e.text)?:continue
                list.addView(ImageView(this).apply{setImageBitmap(b);scaleType=ImageView.ScaleType.FIT_CENTER;contentDescription="Fictional archived illustration"},LinearLayout.LayoutParams(-1,dp(180)))
                list.addView(label("வயது ${e.age} · ${date(e.timestamp)} IST · கற்பனை; அளவீடுகள் அல்ல",12f,green))
            }
        }
    }
    private fun render(){
        val previousScroll=scroll.scrollY
        ageView.text=Development.stage(age)+(if(age>=0) "\nஉருவக வயது: $age வருடம்" else "")
        tabs.forEachIndexed{i,b->b.background=bg(if(i==selected) green else Color.rgb(104,124,115),12)}
        val shown=when(selected){
            0->events.filter{it.kind==Kind.MESSAGE||it.kind==Kind.RESPONSE}
            1->events.filter{it.kind==Kind.GROWTH||it.kind==Kind.ORIGIN}
            2->events.filter{it.kind==Kind.DREAM}
            else->events
        }
        list.removeAllViews()
        if(selected==4)dashboard()
        else if(shown.isEmpty())list.addView(label("பதிவுகள் இன்னும் இல்லை.",16f))
        for(event in if(selected==4)emptyList() else shown.takeLast(200)){
            val card=stack().apply{ background=bg(if(event.role==Role.VOICE)pale else Color.WHITE,12);setPadding(dp(12),dp(9),dp(12),dp(9)) }
            card.addView(label("${event.role.name} · ${event.kind.name} · ${if(event.age<0)"Prenatal" else "Age ${event.age}"} · ${date(event.timestamp)} IST",11f,green))
            card.addView(label(event.text,16f))
            list.addView(card);list.addGap(6)
        }
        composer.visibility=if(selected==0)View.VISIBLE else View.GONE
        memoryActions.visibility=if(selected==3)View.VISIBLE else View.GONE
        sendButton.isEnabled=!busy&&!recording
        micButton.isEnabled=!busy
        voiceSettings.isEnabled=!busy&&!recording
        speakButton.isEnabled=age>=1&&lastReply.isNotBlank()
        if(selected==0)scroll.post{scroll.fullScroll(View.FOCUS_DOWN)}
        if(selected==4)scroll.post{scroll.scrollTo(0,previousScroll)}
    }
    private fun chooseSpeechMode(){
        if(recording||busy)return
        val modes=SpeechMode.values()
        val labels=modes.map{it.display+(if(it.needsConsent)" (online may be used)" else "")}.toTypedArray()
        AlertDialog.Builder(this).setTitle("Voice recognition")
            .setSingleChoiceItems(labels,speechMode.ordinal){dialog,which->
                dialog.dismiss()
                val mode=modes[which]
                if(mode.needsConsent){
                    AlertDialog.Builder(this).setTitle("Use system speech recognition?")
                        .setMessage("உங்கள் குரலை Android speech service (Google/Samsung or installed provider) இணைய சேவையகத்துக்கு அனுப்பக்கூடும். ZERO தானாக இணையத்திற்கு மாறாது. இது இந்த app session-க்கு மட்டும். Raw audio ZERO-வில் சேமிக்கப்படாது; transcript உள்ளூர் நினைவில் சேமிக்கப்படும்.")
                        .setNegativeButton("Cancel",null).setPositiveButton("Allow for this session"){_,_->setSpeechMode(mode)}.show()
                }else setSpeechMode(mode)
            }.setNeutralButton("Download offline model"){_,_->
                voice.requestOfflineModel(if(speechMode.language=="ta-IN")SpeechMode.OFFLINE_TAMIL else SpeechMode.OFFLINE_ENGLISH)
            }.setNegativeButton("Cancel",null).show()
    }
    private fun setSpeechMode(mode:SpeechMode){
        speechMode=mode
        voiceSettings.text="Voice settings · ${mode.display}"
        status.text=if(mode.offline)"Offline speech selected. Tap mic." else "System speech allowed for this session. Tap mic."
    }
    private fun startVoice(){
        voice.listen(speechMode,{text ->
            input.setText(text);input.setSelection(text.length)
            if(voiceMode.isChecked)send(autoSpeak=true)
        },{partial -> if(!voiceMode.isChecked){input.setText(partial);input.setSelection(partial.length)}})
    }
    private fun listen(){
        if(busy)return
        if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED)startVoice()
        else requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO),10)
    }
    override fun onRequestPermissionsResult(requestCode:Int,permissions:Array<out String>,grantResults:IntArray){
        super.onRequestPermissionsResult(requestCode,permissions,grantResults)
        if(requestCode==10 && grantResults.firstOrNull()==PackageManager.PERMISSION_GRANTED)
            startVoice()
        else if(requestCode==10)status.text="Microphone denied. Text remains available."
    }
    private fun send(autoSpeak:Boolean=voiceMode.isChecked){
        val msg=input.text.toString().trim().take(4000)
        if(msg.isBlank()||busy||dead||recording)return
        busy=true;sendButton.isEnabled=false
        executor.execute{
            try{
                val a=archive.reconcile();val reply=archive.talk(a,msg,engine);val e=archive.recent(400)
                runOnUiThread{if(!dead){age=a;lastReply=reply;events=e;busy=false;if(input.text.toString().trim()==msg)input.setText("");render();if(autoSpeak&&age>=1)voice.speak(reply)}}
            }catch(_:Exception){runOnUiThread{if(!dead){busy=false;status.text="Could not save the turn. Please retry.";render()}}}
        }
    }
    private fun chooseImport(){
        if(busy)return
        choosingDocument=true
        startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply{
            addCategory(Intent.CATEGORY_OPENABLE);type="*/*"
        },21)
    }
    private fun passwordDialog(title:String, action:(CharArray)->Unit){
        val field=EditText(this).apply{
            inputType=InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            hint="8+ character passphrase";setSingleLine(true)
        }
        AlertDialog.Builder(this).setTitle(title)
            .setMessage("Use a strong passphrase. It is not stored; keep it safely for recovery.")
            .setView(field).setNegativeButton("Cancel",null)
            .setPositiveButton("Continue"){_,_->
                val pass=field.text.toString().toCharArray();field.text.clear()
                if(pass.size<8){pass.fill('\u0000');status.text="Password must contain at least 8 characters."}
                else action(pass)
            }.show()
    }
    private fun chooseExport(){
        if(busy)return
        passwordDialog("Encrypted memory backup"){pass->
            pendingExportPassword?.fill('\u0000');pendingExportPassword=pass
            choosingDocument=true
            startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE);type="application/octet-stream"
                putExtra(Intent.EXTRA_TITLE,"Project-ZERO-memory.zero")
            },22)
        }
    }
    @Deprecated("Legacy Activity result supported on Android API 28+")
    override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?){
        super.onActivityResult(requestCode,resultCode,data)
        choosingDocument=false
        val uri=data?.data
        if(resultCode!=RESULT_OK||uri==null){
            if(requestCode==22){pendingExportPassword?.fill('\u0000');pendingExportPassword=null};return
        }
        when(requestCode){
            21->readImport(uri)
            22->{val pass=pendingExportPassword ?:return;pendingExportPassword=null;exportMemory(uri,pass)}
            23->{try{
                contentResolver.takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION)
                val old=inbox.folder;inbox.set(uri)
                if(old!=null&&old!=uri)try{contentResolver.releasePersistableUriPermission(old,Intent.FLAG_GRANT_READ_URI_PERMISSION)}catch(_:Exception){}
                refresh(true)
            }catch(_:Exception){status.text="Folder permission unavailable; manual import remains available."}}
        }
    }
    private fun readImport(uri:Uri){
        if(busy){status.text="Archive is busy. Please select the file once more.";return}
        busy=true;status.text="Reading local memory update…";render()
        executor.execute{
            try{
                val bytes=contentResolver.openInputStream(uri)?.use{MemoryTransfer.readLimited(it)}?:error("Cannot read file")
                runOnUiThread{if(!dead){
                    busy=false;render()
                    if(PortableVault.encrypted(bytes))passwordDialog("Unlock memory backup"){pass->decodeImport(bytes,pass)}
                    else decodeImport(bytes,null)
                }}
            }catch(_:Exception){runOnUiThread{if(!dead){busy=false;status.text="Could not read memory update.";render()}}}
        }
    }
    private fun decodeImport(bytes:ByteArray,pass:CharArray?){
        if(busy){pass?.fill('\u0000');return}
        busy=true;render()
        executor.execute{
            try{
                val data=if(pass!=null)PortableVault.open(bytes,pass) else bytes
                val batch=MemoryTransfer.parse(data,pass!=null)
                runOnUiThread{if(!dead){
                    busy=false;render()
                    AlertDialog.Builder(this).setTitle("Apply ${batch.events.size} memory records?")
                        .setMessage("New events are added. Identical IDs are skipped; conflicts are rejected without changing the archive. Fictional records only. No APK reinstall.")
                        .setNegativeButton("Cancel",null)
                        .setPositiveButton("Apply"){_,_->applyMemory(batch)}.show()
                }}
            }catch(_:Exception){runOnUiThread{if(!dead){busy=false;status.text="Invalid update or incorrect backup password. No changes made.";render()}}}
            finally{pass?.fill('\u0000')}
        }
    }
    private fun applyMemory(batch:MemoryBatch){
        if(busy)return
        busy=true;render()
        executor.execute{
            try{
                val (added,duplicates)=archive.merge(batch)
                val a=archive.reconcile();val e=archive.recent(400);val images=archive.recent(12,Kind.PORTRAIT)
                runOnUiThread{if(!dead){age=a;events=e;portraits=images;busy=false;status.text="Memory updated: $added added, $duplicates already present.";render()}}
            }catch(_:Exception){runOnUiThread{if(!dead){busy=false;status.text="Update rejected: conflict, future age or unreadable archive. No overwrite.";render()}}}
        }
    }
    private fun exportMemory(uri:Uri,pass:CharArray){
        if(busy){pass.fill('\u0000');status.text="Archive is busy. Please retry backup.";return}
        busy=true;render()
        executor.execute{
            try{
                val data=PortableVault.seal(MemoryTransfer.backup(archive.exportAll()),pass)
                contentResolver.openOutputStream(uri,"w")?.use{it.write(data)}?:error("Cannot save file")
                runOnUiThread{if(!dead){busy=false;status.text="Encrypted backup saved. Keep your passphrase separately.";render()}}
            }catch(_:Exception){runOnUiThread{if(!dead){busy=false;status.text="Backup failed; existing archive unchanged.";render()}}}
            finally{pass.fill('\u0000')}
        }
    }
    override fun onPause(){
        handler.removeCallbacks(tick)
        if(::voice.isInitialized){if(recording)voice.cancelListening();voice.stopSpeaking()}
        super.onPause()
    }
    override fun onDestroy(){
        dead=true
        handler.removeCallbacks(tick)
        pendingExportPassword?.fill('\u0000');pendingExportPassword=null
        if(::voice.isInitialized)voice.close()
        if(::archive.isInitialized){executor.execute{archive.close()};executor.shutdown()}
        super.onDestroy()
    }
}
