package com.itcast.mediaplayer.music

import android.app.Service
import android.content.Intent
import android.health.connect.datatypes.units.Volume
import android.media.MediaPlayer
import android.os.Binder
import android.os.IBinder
import android.provider.MediaStore
import androidx.lifecycle.MutableLiveData
import com.google.android.material.animation.Positioning
import com.itcast.mediaplayer.R

class MusicService: Service() {
    private val TAG = "MusicService"

    private var mediaPlayer: MediaPlayer? = null

    private var currentPosition = 0

    // 音乐列表
    private var musicList = mutableListOf<MusicInfo>()

    // 播放状态
    val isPlaying = MutableLiveData(false)

    // 播放的音乐
    val currentMusic = MutableLiveData<MusicInfo?>(null)

    // 音量控制
    val currentVolume = MutableLiveData(1.0f)

    // 播放进度
    val currentProgress = MutableLiveData(0)

    // 总时长
    val totalDuration = MutableLiveData(0)

    private val binder = MusicBinder()

    inner class MusicBinder : Binder(){
        fun getService(): MusicService = this@MusicService
    }

    override fun onBind(intent: Intent?): IBinder? {
        return binder
    }

    override fun onCreate() {
        super.onCreate()
        initMusicList()
    }

    private fun initMusicList(){
        musicList.add(MusicInfo("夜曲","周杰伦", R.raw.ye_qu))
        musicList.add(MusicInfo("富士山下","陈奕迅", R.raw.fu_shi_shan_xia))
        musicList.add(MusicInfo("找自己","陶喆", R.raw.zhao_zi_ji))

        // 默认播放第一首
        currentMusic.value = musicList[0]
    }

    fun playMusic(){
        if (mediaPlayer == null){
            initMediaPlayer()
        }

        if (mediaPlayer !== null && !mediaPlayer!!.isPlaying){
            mediaPlayer!!.start()
            isPlaying.value = true
            startProgressUpdate()
        }else if (mediaPlayer == null){
            isPlaying.value = true
            startProgressUpdate()
        }
    }

    fun pauseMusic(){
        if (mediaPlayer != null && mediaPlayer!!.isPlaying){
            mediaPlayer!!.pause()
            isPlaying.value = false
        }else if (mediaPlayer == null && isPlaying.value == true){
            isPlaying.value = false
        }
    }

    fun playPrevious(){
        currentPosition--
        if (currentPosition < 0){
            currentPosition = musicList.size - 1
        }

        currentMusic.value = musicList[currentPosition]
        resetMediaPlayer()
        playMusic()
    }

    fun playNext(){
        currentPosition++
        if (currentPosition >= musicList.size){
            currentPosition = 0
        }

        currentMusic.value = musicList[currentPosition]
        resetMediaPlayer()
        playMusic()
    }

    fun setVolume(volume: Float){
        currentVolume.value = volume
        mediaPlayer?.setVolume(volume,volume)
    }

    fun mute(){
        currentVolume.value = 0f
        mediaPlayer?.setVolume(0f,0f)
    }

    fun unmute(){
        currentVolume.value = 1.0f
        mediaPlayer?.setVolume(1.0f,1.0f)
    }

    fun seekTo(position: Int){
        mediaPlayer?.seekTo(position)
        currentProgress.value = position
    }

    private fun initMediaPlayer(){
        val musicInfo = currentMusic.value
        if (musicInfo!= null && musicInfo.resourceId != 0){
            try {
                mediaPlayer = MediaPlayer.create(this, musicInfo.resourceId)
                mediaPlayer?.setVolume(currentVolume.value ?: 1.0f,currentVolume.value ?: 1.0f)
                mediaPlayer?.setOnCompletionListener {
                    playNext()
                }

                totalDuration.value = mediaPlayer?.duration ?: 0
            }catch (e: Exception){
                e.printStackTrace()
                totalDuration.value = 225000
            }
        }else{
            totalDuration.value = 225000
        }
    }

    private fun resetMediaPlayer(){
        mediaPlayer?.release()
        mediaPlayer = null
        initMediaPlayer()
    }

    private fun startProgressUpdate(){
        Thread{
            while (isPlaying.value == true){
                try {
                    Thread.sleep(1000)
                    val progress = mediaPlayer?.currentPosition ?: 0
                    android.os.Handler(android.os.Looper.getMainLooper()).post {
                        currentProgress.value = progress
                    }
                }catch (e: InterruptedException){
                    e.printStackTrace()
                }
            }
        }.start()
    }


    data class MusicInfo(val title: String,val artist: String,val resourceId: Int)

    override fun onDestroy() {
        super.onDestroy()
        mediaPlayer?.release()
        mediaPlayer = null
    }
}