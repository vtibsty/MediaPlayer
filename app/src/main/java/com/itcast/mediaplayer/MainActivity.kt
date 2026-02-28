package com.itcast.mediaplayer

import android.app.Service
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Bundle
import android.os.IBinder
import android.os.Looper
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Observer
import com.itcast.mediaplayer.music.MusicPlayerActivity
import com.itcast.mediaplayer.music.MusicService
import org.w3c.dom.Text
import java.util.logging.Handler
import kotlin.math.min

class MainActivity : AppCompatActivity() {

    private lateinit var tvSongTitle: TextView
    private lateinit var tvSongArtist: TextView

    private lateinit var ivVinyl: ImageView

    private lateinit var tvCurrentTime: TextView

    private lateinit var tvTotalTime: TextView

    private lateinit var btnPlayPause: ImageButton

    private lateinit var btnPrevious: ImageButton

    private lateinit var btnNext: ImageButton

    private lateinit var sbProgress: SeekBar

    private lateinit var btnVolume: ImageButton

    private lateinit var sbVolume: SeekBar

    private var musicService: MusicService? = null
    private var isMusicServiceBound = false

    private val musicServiceConnection = object : ServiceConnection{
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as MusicService.MusicBinder
            musicService = binder.getService()
            isMusicServiceBound = true

            musicService?.isPlaying?.observe(this@MainActivity, Observer{
                updatePlayPauseButton(it)
            })

            musicService?.currentMusic?.observe(this@MainActivity, Observer{
                updateSongInfo(it)
            })

            musicService?.currentProgress?.observe(this@MainActivity, Observer{
                updateProgress(it)
            })

            musicService?.totalDuration?.observe(this@MainActivity, Observer{
                updateTotalDuration(it)
            })

            musicService?.currentMusic?.value?.let { updateSongInfo(it) }
            musicService?.isPlaying?.value?.let { updatePlayPauseButton(it) }
            musicService?.totalDuration?.value?.let { updateTotalDuration(it) }
            musicService?.totalDuration?.value?.let { updateProgress(it) }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            musicService = null
            isMusicServiceBound = false
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        initViews()

        // 启动服务
        val musicServiceIntent = Intent(this, MusicService::class.java)
        startService(musicServiceIntent)
        bindService(musicServiceIntent,musicServiceConnection, Context.BIND_AUTO_CREATE)

        initListeners()
    }

    // 初始化控件
    private fun initViews(){
        tvSongTitle = findViewById(R.id.tv_music_title)
        tvSongArtist = findViewById(R.id.tv_music_artist)
        ivVinyl = findViewById(R.id.iv_vinyl)
        tvCurrentTime = findViewById(R.id.tv_current_time)
        tvTotalTime = findViewById(R.id.tv_total_time)
        btnPrevious = findViewById(R.id.btn_previous)
        btnNext = findViewById(R.id.btn_next)
        btnPlayPause = findViewById(R.id.btn_play_pause)
        sbProgress = findViewById(R.id.sb_progress)
        btnVolume = findViewById(R.id.btn_volume)
        sbVolume = findViewById(R.id.sb_volume)


    }

    // 播放功能
    private fun initListeners(){
     // 播放与暂停
        btnPlayPause.setOnClickListener {
            musicService?.let { service ->
                if (service.isPlaying.value == true){
                    service.pauseMusic()
                }else{
                    service.playMusic()
                }
            }
        }
     // 上一首
        btnPrevious.setOnClickListener {
            musicService?.playPrevious()
        }
     // 下一首
        btnNext.setOnClickListener {
            musicService?.playNext()
        }
     // 进度条
        sbProgress.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener{
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser){

                }
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {

            }

            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                seekBar?.let {
                    val progress = it.progress
                    val totalDuration = musicService?.totalDuration?.value ?: 225000
                    val seekPosition = (totalDuration * progress / 100).toInt()
                    musicService?.seekTo(seekPosition)
                }
            }
        })
     // 音量控制
        btnVolume.setOnClickListener {
            musicService?.let { service ->
                if (service.currentVolume.value == 0f){
                    service.unmute()
                    btnVolume.setImageResource(R.drawable.ic_volume_control)
                    sbVolume.progress = 100
                }else{
                    service.mute()
                    btnVolume.setImageResource(R.drawable.ic_volume_mute)
                    sbVolume.progress = 0
                }
            }
        }

        sbVolume.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener{
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser){
                    val volume = progress.toFloat() / 100
                    musicService?.setVolume(volume)

                    if (progress == 0){
                        btnVolume.setImageResource(R.drawable.ic_volume_mute)
                    }else{
                        btnVolume.setImageResource(R.drawable.ic_volume_control)
                    }
                }
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {
            }

            override fun onStopTrackingTouch(seekBar: SeekBar?) {
            }
        })

        // 跳转到音乐播放
        val musicArea = findViewById<LinearLayout>(R.id.music_area)
        musicArea.setOnClickListener {
            val intent = Intent(this, MusicPlayerActivity::class.java)
            startActivity(intent)
        }
    }

    // 更新播放&暂停
    private fun updatePlayPauseButton(isPlaying: Boolean){
        if (isPlaying){
            btnPlayPause.setImageResource(R.drawable.ic_music_playing)
        }else{
            btnPlayPause.setImageResource(R.drawable.ic_music_play)
        }
    }

    // 更新歌曲信息
    private fun updateSongInfo(musicInfo: MusicService.MusicInfo?){
        musicInfo?.let {
            tvSongTitle.text = it.title
            tvSongArtist.text = "歌手:${it.artist}"

            updateAlbumArt(it.title)
        }
    }

    // 更新封面图片
    private fun updateAlbumArt(songTitle: String){
        val drawableId = when(songTitle){
            "夜曲" -> R.drawable.ye_qu
            "富士山下" -> R.drawable.fu_shi_shan_xia
            "找自己" -> R.drawable.zhao_zi_ji
            else -> R.mipmap.ic_launcher
        }
        ivVinyl.setImageResource(drawableId)
        ivVinyl.imageTintList = null
    }

    // 更新播放进度
    private fun updateProgress(progress: Int){
        musicService?.totalDuration?.value?.let { totalDuration ->
            if (totalDuration > 0){
                val progressPercent = (progress.toFloat() / totalDuration * 100).toInt()
                sbProgress.progress = progressPercent
            }
        }

        // 更新播放时间
        val minutes = progress / 1000 / 60
        val seconds = progress / 1000 % 60
        tvCurrentTime.text = String.format("%d:%02d", minutes,seconds)
    }

    // 更新总时长
    private fun updateTotalDuration(duration: Int){
        val minutes = duration / 1000 / 60
        val seconds = duration / 1000 % 60
        tvTotalTime.text = String.format("%d:%02d",minutes,seconds)
    }

    private fun onDestory(){
        super.onDestroy()
        if (isMusicServiceBound){
            unbindService(musicServiceConnection)
            isMusicServiceBound = false
        }
    }

}