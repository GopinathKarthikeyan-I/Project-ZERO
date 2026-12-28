package com.projectzero.companion

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import java.util.concurrent.Executors
import java.util.concurrent.Future

class GrowthWorker : JobService() {
    private val executor=Executors.newSingleThreadExecutor()
    private var task:Future<*>?=null
    override fun onStartJob(params:JobParameters):Boolean {
        task=executor.submit {
            var retry=false
            try { Archive(applicationContext).use{it.reconcile()} } catch(_:Exception){retry=true}
            if(!Thread.currentThread().isInterrupted)jobFinished(params,retry)
        }
        return true
    }
    override fun onStopJob(params:JobParameters):Boolean { task?.cancel(true);return true }
    override fun onDestroy(){executor.shutdownNow();super.onDestroy()}
    companion object {
        private const val ID=7021
        fun schedule(context:Context){
            val scheduler=context.getSystemService(JobScheduler::class.java)
            if(scheduler.getPendingJob(ID)==null){
                scheduler.schedule(JobInfo.Builder(ID,ComponentName(context,GrowthWorker::class.java))
                    .setPeriodic(24L*60*60*1000).setPersisted(true).build())
            }
        }
    }
}
