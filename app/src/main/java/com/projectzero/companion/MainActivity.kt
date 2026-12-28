package com.projectzero.companion

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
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
    private val tabs=mutableListOf<Button>()
    private val executor=Executors.newSingleThreadExecutor()
    private var age=-1
    private var selected=0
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
        createUi()
        voice=VoiceIO(this){ message -> runOnUiThread { if(!dead) status.text=message } }
        GrowthWorker.schedule(this)
        refresh()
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
        listOf("பேச்சு","வளர்ச்சி","கனவு","நினைவு").forEachIndexed {i,t ->
            val b=button(t){selected=i;render()}; tabs.add(b);tabRow.addWeighted(b)
        }
        root.addView(tabRow)
        root.addGap(8)
        list=stack()
        scroll=ScrollView(this).apply {isFillViewport=true;addView(list)}
        root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        composer=stack()
        input=EditText(this).apply{hint="ZEROவிடம் பேசுங்கள்";textSize=17f;minLines=1;maxLines=4;setTextColor(ink);setHintTextColor(Color.DKGRAY)}
        composer.addView(input)
        val actions=row()
        actions.addWeighted(button("குரல்"){listen()})
        sendButton=button("அனுப்பு"){send()};actions.addWeighted(sendButton)
        speakButton=button("கேள்"){voice.speak(lastReply)};actions.addWeighted(speakButton)
        composer.addView(actions)
        root.addView(composer)
        status=label("Offline demo · not an AI model",12f,green)
        root.addView(status)
        setContentView(root)
        render()
    }
    private fun refresh(){
        if(busy||dead) return
        busy=true
        executor.execute {
            try{
                val a=archive.reconcile(Instant.now());val e=archive.recent(400)
                runOnUiThread{if(!dead){age=a;events=e;busy=false;render()}}
            } catch(_:Exception){runOnUiThread{if(!dead){busy=false;status.text="Archive unavailable. Existing records not reset.";render()}}}
        }
    }
    override fun onResume(){super.onResume();if(::archive.isInitialized)refresh()}
    private fun render(){
        ageView.text=Development.stage(age)+(if(age>=0) "\nஉருவக வயது: $age வருடம்" else "")
        tabs.forEachIndexed{i,b->b.background=bg(if(i==selected) green else Color.rgb(104,124,115),12)}
        val shown=when(selected){
            0->events.filter{it.kind==Kind.MESSAGE||it.kind==Kind.RESPONSE}
            1->events.filter{it.kind==Kind.GROWTH||it.kind==Kind.ORIGIN}
            2->events.filter{it.kind==Kind.DREAM}
            else->events
        }
        list.removeAllViews()
        if(shown.isEmpty())list.addView(label("பதிவுகள் இன்னும் இல்லை.",16f))
        for(event in shown.takeLast(200)){
            val card=stack().apply{ background=bg(if(event.role==Role.VOICE)pale else Color.WHITE,12);setPadding(dp(12),dp(9),dp(12),dp(9)) }
            card.addView(label("${event.role.name} · ${event.kind.name} · ${if(event.age<0)"Prenatal" else "Age ${event.age}"}",11f,green))
            card.addView(label(event.text,16f))
            list.addView(card);list.addGap(6)
        }
        composer.visibility=if(selected==0)View.VISIBLE else View.GONE
        sendButton.isEnabled=!busy
        speakButton.isEnabled=age>=1&&lastReply.isNotBlank()
        if(selected==0)scroll.post{scroll.fullScroll(View.FOCUS_DOWN)}
    }
    private fun listen(){
        if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED)
            voice.listen{input.setText(it);input.setSelection(it.length)}
        else requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO),10)
    }
    override fun onRequestPermissionsResult(requestCode:Int,permissions:Array<out String>,grantResults:IntArray){
        super.onRequestPermissionsResult(requestCode,permissions,grantResults)
        if(requestCode==10 && grantResults.firstOrNull()==PackageManager.PERMISSION_GRANTED)
            voice.listen{input.setText(it);input.setSelection(it.length)}
        else if(requestCode==10)status.text="Microphone denied. Text remains available."
    }
    private fun send(){
        val msg=input.text.toString().trim().take(4000)
        if(msg.isBlank()||busy||dead)return
        busy=true;sendButton.isEnabled=false
        executor.execute{
            try{
                val a=archive.reconcile();val reply=archive.talk(a,msg,engine);val e=archive.recent(400)
                runOnUiThread{if(!dead){age=a;lastReply=reply;events=e;busy=false;if(input.text.toString().trim()==msg)input.setText("");render()}}
            }catch(_:Exception){runOnUiThread{if(!dead){busy=false;status.text="Could not save the turn. Please retry.";render()}}}
        }
    }
    override fun onDestroy(){
        dead=true
        if(::voice.isInitialized)voice.close()
        if(::archive.isInitialized){executor.execute{archive.close()};executor.shutdown()}
        super.onDestroy()
    }
}
