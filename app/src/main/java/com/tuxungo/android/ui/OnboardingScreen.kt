package com.tuxungo.android.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private data class GuidePage(val title: String, val body: String)

/**
 * Full-screen guide shown the first time the app opens after an
 * install or a version update (and re-openable from the home
 * footer): welcome, what is new, the feature tour, the model story
 * and the declarations. Seven pages, skippable.
 */
@Composable
fun OnboardingScreen(
    versionName: String,
    isUpdate: Boolean,
    whatsNew: String,
    onFinish: () -> Unit
) {
    val pages = listOf(
        GuidePage(
            if (isUpdate) "已更新到 $versionName" else "欢迎来到 TuxunGo",
            "一款免费、开源、完全离线的围棋 App，内置 KataGo 引擎。" +
                "人对人、人对 AI、AI 对 AI 都能下，棋盘 5–25 路任意宽高，让子、贴目、棋钟全都可调。" +
                "两个人用真棋盘下棋时，还能把手机当棋钟用。" +
                "外观也能调：默认米黄木纹棋盘（榧木实纹等皮肤可选），棋盘默认贴满屏幕宽度、不带坐标（坐标可在设置里打开），设置里能开深色模式。"
        ),
        GuidePage("本版更新", whatsNew),
        GuidePage(
            "对弈与 AI",
            "· AI 托管：黑白双方可以各用一个模型、各设一个强度，互相对打或帮你下\n" +
                "· 模拟人类落子：选点像真人棋手，强搜索兜底不放水\n" +
                "· AI 定级：想打升降级对局的感觉，在开局设置或对局的 AI 面板里选 18 级到 9 段的定级 AI——它按真人棋谱学下棋、会犯那个级别的毛病；每盘战绩记进个人统计\n" +
                "· 棋力自测：个人统计页（主页连点吉祥物 5 下打开）会按你的定级战绩和死活题完成度，粗估一个棋力区间，依据逐条列清\n" +
                "· 专注模式藏起所有提示，一色棋全靠记忆，系列赛让两个 AI 连打多局\n" +
                "· 猜先：点一下随机分黑白，不用真的抓子猜单双\n" +
                "· 摆棋：主页的「摆棋（自己摆局面开局）」能自由摆一个残局或题目局面，摆好直接开局对弈\n" +
                "· 智能裁判（设置里开）：局面定型后自动数目判终，不用手动点死子；全实力 AI 大势已去时会提议认输，同意与否由你定\n" +
                "· AI 故意失误（设置或对局的 AI 面板里开）：全力的 AI 稳赢时，每局随机 1～2 手故意下出明显的失误——仍保证赢、大龙打架时不放；那颗子标红色书法「恶」，复盘里会专门标出来，不算恶手\n" +
                "· AI 故意俗手（对局的 AI 面板里按黑/白单独开）：和故意失误是两回事——失误是明显的错招，俗手是看着自然、其实明显吃亏的棋（胜率亏 15%～24%）；任何一方都能开，但只在中盘出手：第 60 手起、场上地盘过半定型才下，每局 1～2 手、两次间隔至少 30 手，那颗子标蓝色书法「俗」。AI 分析里也会标俗手：时机合适时，候选点角上带蓝色「俗」小徽的那一手就是（列表里也写（俗）），点中它上方还会浮出蓝色「俗手」标签；出现俗手的那一轮分析只显示一选和俗手，二选、人类选点先收起，下一轮恢复正常"
        ),
        GuidePage(
            "分析与训练",
            "· AI 分析给候选着点、胜率和变化图：标记是扁平的纯色圆点——AI 一选淡黄色、人类一选紫色、两个一选撞在同一点是橙色，其余名次都是白色；点选落子点时，棋盘上方会浮出同色的小标签告诉你那是第几选\n" +
                "· 定局标记有三种，都是书法体小徽章、留在子上不消失：一局可以有多个。红色「绝」是全局定局——胜率长时间稳在 94% 以上、地盘基本分完、落后方把剩下的空全占了也翻不了盘；蓝色「定」是局部定型——一条大龙定死/补活、或一片区域归属定死，只管那一片；绿色「销」是谁把劫消了，消劫的那手就有，对局中当场出现\n" +
                "· 每个标记都有理由：复盘里点带标记的子，棋盘下面会写明为什么判它；「整局讲评」里每条标记也都列着、点一条跳到那一手\n" +
                "· 局内走势一次只看一方：点「看 黑/白」切换，图里只画选中那方的胜率线，金色目差线也是同一方视角，绿点是五五开的位置\n" +
                "· 形势判断按目数明细算账：活子、空、贴目、死子一笔笔列清，棋盘上的领地颜色越深归属越确定\n" +
                "· 对局时胜率在后台悄悄算好，终局复盘秒开，恶手妙手自动标出；胜率图下面还有「整局讲评」：本局转折点、最严重的几步恶手（点一条直接跳到那一手）和双方总账\n" +
                "· 复盘能看任意一手当时的领地，并附这手的形势判断明细（活子、空、贴目、领先目数）\n" +
                "· SGF 导入：棋谱库右上角「导入」，把在其他平台下的棋谱、下载的职业棋谱导进来复盘（选文件或从剪贴板，一份文件多局也行）\n" +
                "· 猜一选（还能用你自己的棋谱出题）、死活题（有限时挑战）两种训练，错题会自动进错题本"
        ),
        GuidePage(
            "看懂形势判断",
            "· 胜率和目数差是两回事：胜率说谁赢面大，目数差说大概领先多少；局面平稳时两个一起看，乱战时先看胜率\n" +
                "· 棋盘上颜色越深的地方，归属越确定；颜色浅、发灰的地带是还没定型的「势力」，后面几手就可能翻盘\n" +
                "· 判断面板里的「可信度」低，多半是棋形还没定型，或者有大龙对杀——内置轻量模型在复杂对杀里本来就拿不准，换强力模型会明显更稳\n" +
                "· 判断是分两步的：先快速估算，局面已经定型就直接出结果；还在争夺中的局面会自动再深入算一遍，所以简单局面出结果特别快\n" +
                "· 分析和判断里有一行「比分范围」：引擎估算的最终比分大概率落在的区间。中盘范围宽是正常的，越接近终局越窄——范围越窄，这个判断越可信\n" +
                "· 死子判定可以在设置 → 形势判断里调严格程度：拿不准的棋，宁可调保守一点，最后数目时还能手动改；那一页的计算量、着色浓淡等可调范围都很宽，可以慢慢试出自己看着舒服的"
        ),
        GuidePage(
            "模型",
            "· 轻量模型：内置，速度快，日常对局和分析够用\n" +
                "· 人类风格模型：内置，配合「模拟人类落子」和人类一选使用\n" +
                "· 强力模型：判断明显更准，改为免费按需下载（约 98 MB），在模型库里点下载即可，不下也不影响使用\n" +
                "· 所有模型都能删除腾空间（预装的删除后可免费恢复），也能导入你自己的 KataGo 模型"
        ),
        GuidePage(
            "声明",
            "· 没有账号、不收集数据：棋谱、设置、进度全都存在你的手机里，可在设置里一键备份导出\n" +
                "· 只有两处会联网，且都要你亲手点：设置里的「检查更新」，和下载强力模型\n" +
                "· AI 的判断和推荐仅供参考，正式比赛请以裁判为准\n" +
                "· 本 App 以 GPLv3 开源，引擎 KataGo 遵循 MIT 许可，感谢开源社区"
        )
    )
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()
    val lastPage = pagerState.currentPage == pages.size - 1

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Mascot(modifier = Modifier.size(46.dp))
                Spacer(modifier = Modifier.size(12.dp))
                Text(
                    text = "TuxunGo",
                    style = MaterialTheme.typography.headlineLargeEmphasized
                )
                Spacer(modifier = Modifier.weight(1f))
                if (!lastPage) {
                    TextButton(onClick = { Haptics.click(); onFinish() }) { Text("跳过") }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f)
            ) { page ->
                val p = pages[page]
                // Each page scrolls on its own (2.69.0): the guide
                // texts are long, and on a short screen a plain
                // Column clipped them with no way to read the rest.
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = p.title,
                        style = MaterialTheme.typography.titleLargeEmphasized
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(text = p.body, style = MaterialTheme.typography.bodyLarge)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                for (i in pages.indices) {
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .size(if (i == pagerState.currentPage) 9.dp else 7.dp)
                            .background(
                                if (i == pagerState.currentPage) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                },
                                CircleShape
                            )
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            GameButton(
                text = if (lastPage) "开始使用" else "下一页（${pagerState.currentPage + 1}/${pages.size}）",
                onClick = {
                    if (lastPage) {
                        onFinish()
                    } else {
                        scope.launch {
                            pagerState.animateScrollToPage(pagerState.currentPage + 1)
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
