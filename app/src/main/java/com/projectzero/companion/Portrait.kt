package com.projectzero.companion

import android.content.Context
import android.graphics.*
import android.view.View
import java.util.Base64

/** Imported images are fictional illustrations, never live observations. */
object Portrait {
    const val MAX_TEXT = 500_000
    fun bytes(body:String):ByteArray {
        val value=body.substringAfter('\n',body)
        require(value.length<=MAX_TEXT)
        val prefix=when {
            value.startsWith("data:image/jpeg;base64,")->"data:image/jpeg;base64,"
            value.startsWith("data:image/png;base64,")->"data:image/png;base64,"
            else->error("Only JPEG or PNG illustration supported")
        }
        return Base64.getDecoder().decode(value.substring(prefix.length)).also {
            require(it.size<=360_000)
            val o=BitmapFactory.Options().apply{inJustDecodeBounds=true}
            BitmapFactory.decodeByteArray(it,0,it.size,o)
            require(o.outWidth in 1..768 && o.outHeight in 1..768)
            require(o.outMimeType == if(prefix.contains("jpeg"))"image/jpeg" else "image/png")
        }
    }
    fun decode(body:String):Bitmap?=try {val b=bytes(body);BitmapFactory.decodeByteArray(b,0,b.size)}catch(_:Exception){null}
}

/** A deliberately schematic, locally rendered developmental figure. Not an ultrasound or portrait. */
class StageDiagram(context:Context, private val age:Int):View(context) {
    private val p=Paint(Paint.ANTI_ALIAS_FLAG)
    private val warm=Color.rgb(228,171,132)
    private val shadow=Color.rgb(130,82,68)
    private val shirt=Color.rgb(89,147,139)
    override fun onDraw(canvas:Canvas){
        super.onDraw(canvas)
        val scale=minOf(width/340f,height/240f)
        if(scale<=0f)return
        canvas.save();canvas.translate((width-340*scale)/2,(height-240*scale)/2);canvas.scale(scale,scale)
        p.shader=LinearGradient(0f,0f,340f,240f,Color.rgb(18,42,48),Color.rgb(44,87,83),Shader.TileMode.CLAMP)
        canvas.drawRoundRect(0f,0f,340f,240f,18f,18f,p);p.shader=null
        p.color=Color.argb(80,167,220,198);p.style=Paint.Style.STROKE;p.strokeWidth=1.2f
        for(r in listOf(48f,78f,104f))canvas.drawCircle(170f,120f,r,p)
        p.style=Paint.Style.FILL
        fun oval(l:Float,t:Float,r:Float,b:Float,c:Int){p.color=c;canvas.drawOval(l,t,r,b,p)}
        fun limb(x:Float,y:Float,x2:Float,y2:Float,w:Float,c:Int){
            p.color=c;p.strokeWidth=w;p.strokeCap=Paint.Cap.ROUND;canvas.drawLine(x,y,x2,y2,p)
        }
        if(age<0){
            oval(88f,18f,252f,222f,Color.rgb(114,67,72))
            oval(101f,30f,239f,208f,Color.rgb(160,100,97))
            canvas.save();canvas.rotate(-25f,170f,120f)
            oval(146f,88f,201f,161f,warm);oval(132f,49f,196f,116f,warm)
            limb(182f,119f,143f,139f,14f,warm);limb(143f,139f,154f,112f,12f,warm)
            limb(180f,151f,155f,176f,16f,warm);limb(155f,176f,130f,155f,12f,warm)
            p.color=shadow;p.strokeWidth=2f;canvas.drawLine(143f,82f,154f,82f,p)
            canvas.restore()
        }else{
            val bodyH=when{age==0->90f;age<3->120f+age*6;age<=12->135f+age*3;else->194f}
            val top=220f-bodyH
            val head=when{age==0->24f;age<3->25f;age<=12->23f;else->21f}
            val center=170f
            oval(center-head,top,center+head,top+head*2,warm)
            if(age>0)oval(center-head,top-1,center+head,top+head*.55f,if(age>=60)Color.LTGRAY else Color.rgb(43,38,37))
            val shoulder=top+head*2+7f;val waist=shoulder+(bodyH-head*2-12)*.42f
            val half=when{age<3->21f;age<=12->25f;else->32f}
            oval(center-half,shoulder,center+half,waist+13,if(age==0)Color.rgb(203,219,205) else shirt)
            limb(center-half+4,shoulder+4,center-half-12,waist,if(age<3)12f else 14f,warm)
            limb(center+half-4,shoulder+4,center+half+12,waist,if(age<3)12f else 14f,warm)
            limb(center-12,waist,center-16,213f,if(age<3)14f else 19f,if(age==0)warm else Color.rgb(44,65,78))
            limb(center+12,waist,center+16,213f,if(age<3)14f else 19f,if(age==0)warm else Color.rgb(44,65,78))
            p.color=shadow;canvas.drawCircle(center-7,top+head+2,2f,p);canvas.drawCircle(center+7,top+head+2,2f,p)
            p.strokeWidth=2f;canvas.drawLine(center-5,top+head+11,center+5,top+head+11,p)
        }
        canvas.restore()
    }
}
