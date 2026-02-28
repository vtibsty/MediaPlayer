package com.itcast.mediaplayer.music

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Bundle
import android.os.IBinder
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.SeekBar
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Observer
import com.itcast.mediaplayer.R
import kotlin.compareTo
import kotlin.text.toInt
import kotlin.times

class MusicPlayerActivity : AppCompatActivity() {

    // 控件引用
    private lateinit var tvSongTitle: TextView
    private lateinit var tvSongArtist: TextView
    private lateinit var tvCurrentTime: TextView
    private lateinit var tvTotalTime: TextView
    private lateinit var tvVolume: TextView
    private lateinit var tvLyrics: TextView
    private lateinit var btnPlayPause: ImageButton
    private lateinit var btnPrevious: ImageButton
    private lateinit var btnNext: ImageButton
    private lateinit var btnMute: ImageButton
    private lateinit var sbProgress: SeekBar
    private lateinit var sbVolume: SeekBar
    private lateinit var ivAlbumArt: ImageView

    // 音乐服务
    private var musicService: MusicService? = null
    private var isServiceBound = false

    // 服务连接
    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as MusicService.MusicBinder
            musicService = binder.getService()
            isServiceBound = true

            // 观察播放状态
            musicService?.isPlaying?.observe(this@MusicPlayerActivity, Observer {
                updatePlayPauseButton(it)
            })

            // 观察当前音乐
            musicService?.currentMusic?.observe(this@MusicPlayerActivity, Observer {
                updateSongInfo(it)
            })

            // 观察音量
            musicService?.currentVolume?.observe(this@MusicPlayerActivity, Observer {
                updateVolumeDisplay(it)
            })

            // 观察播放进度
            musicService?.currentProgress?.observe(this@MusicPlayerActivity, Observer {
                updateProgress(it)
            })

            // 观察总时长
            musicService?.totalDuration?.observe(this@MusicPlayerActivity, Observer {
                updateTotalDuration(it)
            })

            // 初始更新
            musicService?.currentMusic?.value?.let { updateSongInfo(it) }
            musicService?.isPlaying?.value?.let { updatePlayPauseButton(it) }
            musicService?.currentVolume?.value?.let { updateVolumeDisplay(it) }
            musicService?.currentProgress?.value?.let { updateProgress(it) }
            musicService?.totalDuration?.value?.let { updateTotalDuration(it) }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            musicService = null
            isServiceBound = false
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_music_player)

        // 初始化控件
        initViews()

        // 绑定音乐服务
        val musicServiceIntent = Intent(this, MusicService::class.java)
        startService(musicServiceIntent)
        bindService(musicServiceIntent, serviceConnection, Context.BIND_AUTO_CREATE)

        // 初始化监听器
        initListeners()
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isServiceBound) {
            unbindService(serviceConnection)
            isServiceBound = false
        }
    }

    // 初始化控件
    private fun initViews() {
        tvSongTitle = findViewById(R.id.tv_song_title)
        tvSongArtist = findViewById(R.id.tv_song_artist)
        tvCurrentTime = findViewById(R.id.tv_current_time)
        tvTotalTime = findViewById(R.id.tv_total_time)
        tvVolume = findViewById(R.id.tv_volume)
        tvLyrics = findViewById(R.id.tv_lyrics)
        btnPlayPause = findViewById(R.id.btn_play_pause)
        btnPrevious = findViewById(R.id.btn_previous)
        btnNext = findViewById(R.id.btn_next)
        btnMute = findViewById(R.id.btn_mute)
        sbProgress = findViewById(R.id.sb_progress)
        sbVolume = findViewById(R.id.sb_volume)
        ivAlbumArt = findViewById(R.id.iv_album_art)
    }

    // 初始化监听器
    private fun initListeners() {
        // 播放/暂停按钮
        btnPlayPause.setOnClickListener {
            musicService?.let { service ->
                if (service.isPlaying.value == true) {
                    service.pauseMusic()
                } else {
                    service.playMusic()
                }
            }
        }

        // 上一曲按钮
        btnPrevious.setOnClickListener {
            musicService?.playPrevious()
        }

        // 下一曲按钮
        btnNext.setOnClickListener {
            musicService?.playNext()
        }

        // 静音按钮
        btnMute.setOnClickListener {
            musicService?.let { service ->
                if (service.currentVolume.value == 0f) {
                    // 取消静音
                    service.unmute()
                    btnMute.setImageResource(R.drawable.ic_volume_control)
                } else {
                    // 静音
                    service.mute()
                    btnMute.setImageResource(R.drawable.ic_volume_mute)
                }
            }
        }

        // 音量滑块
        sbVolume.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    val volume = progress / 100f
                    musicService?.setVolume(volume)
                    // 更新静音按钮图标
                    if (progress == 0) {
                        btnMute.setImageResource(R.drawable.ic_volume_mute)
                    } else {
                        btnMute.setImageResource(R.drawable.ic_volume_control)
                    }
                }
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        // 进度条
        sbProgress.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    // 这里可以添加拖动进度的逻辑
                }
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                seekBar?.let {
                    val progress = it.progress
                    // 计算实际的播放位置
                    val totalDuration = musicService?.totalDuration?.value ?: 225000
                    val seekPosition = (totalDuration * progress / 100).toInt()
                    musicService?.seekTo(seekPosition)
                }
            }
        })

    }

    // 更新播放/暂停按钮
    private fun updatePlayPauseButton(isPlaying: Boolean) {
        if (isPlaying) {
            btnPlayPause.setImageResource(R.drawable.ic_music_playing)
        } else {
            btnPlayPause.setImageResource(R.drawable.ic_music_play)
        }
    }

    // 更新歌曲信息
    private fun updateSongInfo(musicInfo: MusicService.MusicInfo?) {
        musicInfo?.let {
            tvSongTitle.text = it.title
            tvSongArtist.text = it.artist
            // 更新封面图片
            updateAlbumArt(it.title)
            // 更新歌词
            updateLyrics(it.title)
        }
    }

    // 更新封面图片
    private fun updateAlbumArt(songTitle: String) {
        val drawableId = when (songTitle) {
            "夜曲" -> R.drawable.ye_qu
            "富士山下" -> R.drawable.fu_shi_shan_xia
            "找自己" -> R.drawable.zhao_zi_ji
            else -> R.mipmap.ic_launcher
        }
        ivAlbumArt.setImageResource(drawableId)
    }

    // 更新播放进度
    private fun updateProgress(progress: Int) {
        val minutes = progress / 1000 / 60
        val seconds = progress / 1000 % 60
        tvCurrentTime.text = String.format("%02d:%02d", minutes, seconds)

        // 更新进度条
        musicService?.totalDuration?.value?.let { totalDuration ->
            if (totalDuration > 0) {
                val progressPercent = (progress.toFloat() / totalDuration * 100).toInt()
                sbProgress.progress = progressPercent
            }
        }
    }

    // 更新总时长
    private fun updateTotalDuration(duration: Int) {
        val minutes = duration / 1000 / 60
        val seconds = duration / 1000 % 60
        tvTotalTime.text = String.format("%02d:%02d", minutes, seconds)
    }

    // 更新音量显示
    private fun updateVolumeDisplay(volume: Float) {
        val volumePercent = (volume * 100).toInt()
        tvVolume.text = "$volumePercent%"
        sbVolume.progress = volumePercent
    }

    // 更新歌词
    private fun updateLyrics(songTitle: String) {
        // 这里简化处理，实际需要解析歌词文件
        when (songTitle) {
            "夜曲" -> {
                tvLyrics.text = "一群嗜血的蚂蚁 被腐肉所吸引\n我面无表情 看孤独的风景\n失去你 爱恨开始分明\n失去你 还有什么事好关心\n当鸽子不再象征和平\n我终于被提醒\n广场上喂食的是秃鹰\n我用漂亮的押韵\n形容被掠夺一空的爱情\n啊 乌云开始遮蔽 夜色不干净\n公园里 葬礼的回音 在漫天飞行\n送你的白色玫瑰 在纯黑的环境凋零\n乌鸦在树枝上诡异的很安静\n静静听 我黑色的大衣\n想温暖你 日渐冰冷的回忆\n走过的 走过的 生命\n啊 四周弥漫雾气\n我在空旷的墓地\n老去后还爱你\n为你弹奏萧邦的夜曲\n纪念我死去的爱情\n跟夜风一样的声音\n心碎的很好听\n手在键盘敲很轻\n我给的思念很小心\n你埋葬的地方叫幽冥\n为你弹奏萧邦的夜曲\n纪念我死去的爱情\n而我为你隐姓埋名\n在月光下弹琴\n对你心跳的感应\n还是如此温热亲近\n怀念你那鲜红的唇印\n那些断翅的蜻蜓 散落在这森林\n而我的眼睛 没有丝毫同情\n失去你 泪水混浊不清\n失去你 我连笑容都有阴影\n风在长满青苔的屋顶\n嘲笑我的伤心\n像一口没有水的枯井\n我用凄美的字型\n描绘后悔莫及的那爱情\n为你弹奏萧邦的夜曲\n纪念我死去的爱情\n跟夜风一样的声音\n心碎的很好听\n手在键盘敲很轻\n我给的思念很小心\n你埋葬的地方叫幽冥\n为你弹奏萧邦的夜曲\n纪念我死去的爱情\n而我为你隐姓埋名\n在月光下弹琴\n对你心跳的感应\n还是如此温热亲近\n怀念你那鲜红的唇印\n一群嗜血的蚂蚁 被腐肉所吸引\n我面无表情 看孤独的风景\n失去你 爱恨开始分明\n失去你 还有什么事好关心\n当鸽子不再象征和平\n我终于被提醒\n广场上喂食的是秃鹰\n我用漂亮的押韵\n形容被掠夺一空的爱情"
            }
            "富士山下" -> {
                tvLyrics.text = "拦路雨偏似雪花 饮泣的你冻吗\n这风褛我给你磨到有襟花\n连调了职也不怕 怎么始终牵挂\n苦心选中今天想车你回家\n原谅我不再送花 伤口应要结疤\n花瓣铺满心里坟场才害怕\n如若你非我不嫁 彼此终必火化\n一生一世等一天需要代价\n谁都只得那双手 靠拥抱亦难任你拥有\n要拥有必先懂失去怎接受\n曾沿着雪路浪游 为何为好事泪流\n谁能凭爱意要富士山私有\n何不把悲哀感觉 假设是来自你虚构\n试管里找不到它染污眼眸\n前尘硬化像石头 随缘地抛下便逃走\n我绝不罕有 往街里绕过一周\n我便化乌有\n情人节不要说穿 只敢抚你发端\n这种姿态可会令你更心酸\n留在汽车里取暖 应该怎么规劝\n怎么可以将手腕忍痛划损\n人活到几岁算短 失恋只有更短\n归家需要几里路谁能预算\n忘掉我跟你恩怨 樱花开了几转\n东京之旅一早比一世遥远\n谁都只得那双手 靠拥抱亦难任你拥有\n要拥有必先懂失去怎接受\n曾沿着雪路浪游 为何为好事泪流\n谁能凭爱意要富士山私有\n何不把悲哀感觉 假设是来自你虚构\n试管里找不到它染污眼眸\n前尘硬化像石头 随缘地抛下便逃走\n我绝不罕有 往街里绕过一周\n我便化乌有\n你还嫌不够 我把这陈年风褛\n送赠你解咒"
            }
            "找自己" -> {
                tvLyrics.text = "昨天晚上做了个梦 \n我走进撒哈拉沙漠 \n空无一人站在太阳下 \n摄氏六十六点六度 \n快要焚化我的眼珠 \n忽然一场大雨降下来 \n汗水被那雨水冲走 \n结束四十天的折磨 \n荒漠已然变成了绿洲 \n彩虹下有一棵大树 \n大树上有一个苹果 \n咬下一口 我就全明白 \n可不可以让我再 让我 \n再一次回到那个美丽世界里 \n找自己 找自己 \n哗啦啦啦啦 天在下雨 \n哗啦啦啦啦 云在哭泣 \n哗啦啦啦啦 滴入我的心 \n不用说我只会胡思乱想 \n不用跟我说我只会妄想 \n哗啦啦啦啦 让我去淋雨 \n我只希望能够再 能够 \n再一次回到那个美丽时光里 \n找自己 \n挤在公车像个沙丁鱼 \n上班下班每天是规律 \n这么多的人到哪里去 \n每个面孔写着无奈 \n爸爸妈妈彼此没有爱 \n难道这就是生命的真理 \n可不可以让我再 让我 \n再一次回到那个美丽世界里 \n去逃避 去逃避 \n哗啦啦啦啦 天在下雨 \n哗啦啦啦啦 云在哭泣 \n哗啦啦啦啦 滴入我的心 \n不用说我只会胡思乱想 \n不用跟我说我只会妄想 \n哗啦啦啦啦 让我去淋雨 \n我只希望能够再 能够 \n再一次回到那个美丽时光里 \n找自己 \n躲在我的屋檐下面 \n睡在我的被单里面 \n听着细雨 滴滴答答 \n滴滴答答 滴滴答答 \n哗啦啦啦啦 天在下雨 \n哗啦啦啦啦 云在哭泣 \n哗啦啦啦啦 滴入我的心 \n不用说我只会胡思乱想 \n不用跟我说我只会妄想 \n哗啦啦啦啦 让我去淋雨 \n我只希望能够再 能够 \n再一次回到那个美丽时光里 \n找回自己 \n哗啦啦啦啦 天在下雨 \n哗啦啦啦啦 云在哭泣 \n哗啦啦啦啦 滴入我的心 \n不用说我只会胡思乱想 \n不用跟我说我只会妄想 \n哗啦啦啦啦 让我去淋雨 \n我只希望能够再 能够 \n再一次回到那个美丽时光里 \nDa La La Do \n不用说我只会胡思乱想 \n不用跟我说我只会妄想 \n哗啦啦啦啦 让我去淋雨 \n我只希望能够再 能够 \n再一次回到那个美丽时光里 \n哗啦啦啦啦 天在下雨 \n哗啦啦啦啦 云在哭泣 \n哗啦啦啦啦 滴入我的心 \n滴入我的心 \n不用说我只会胡思乱想 \n不用跟我说我只会妄想 \n哗啦啦啦啦 让我去淋雨 \n我只希望能够再 能够 \n再一次 \n找自己"
            }
            else -> {
                tvLyrics.text = "歌词显示区域\n\n暂无歌词"
            }
        }
    }
}