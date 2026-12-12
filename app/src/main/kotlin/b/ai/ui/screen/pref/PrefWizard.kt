/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-09 12:30:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.pref

import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.core.cfg.pref.MbtiQ
import b.ai.core.cfg.pref.PrefData
import b.ai.core.cfg.pref.UserPref
import b.ai.core.data.profile.Profiles
import b.ai.ui.dialog.ScrimCard
import b.ai.ui.glass.glassScrollState
import b.ai.ui.glass.liquidBg
import b.ai.ui.glass.pageBg
import b.ai.ui.widget.CardBox
import b.ai.ui.widget.Field
import b.ai.ui.widget.GhostButton
import b.ai.ui.widget.IcBack
import b.ai.ui.widget.IcTick
import b.ai.ui.widget.PrimaryButton
import b.ai.ui.widget.SectionTitle
import b.ai.ui.widget.SelectField
import b.ai.ui.widget.tap
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.AccentBlueSoft
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.SurfaceWhite
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Total step count of the wizard, the last one being the finished animation. */
private const val PREF_LAST = 5

/**
 * Shared state for the preference wizard.
 *
 * The wizard is a full screen page mounted at the root of MainActivity, so both the settings
 * page and the onboarding flow only flip [wizard] instead of owning the screen themselves.
 * [fromSetup] tells the root where to return after the wizard finishes: resume the onboarding
 * flow at the agreement step, or simply uncover the page below.
 */
object PrefUi {

    /** Whether the wizard is on screen. */
    var wizard by mutableStateOf(false)

    /** Opened from the onboarding flow, so finishing it has to resume that flow. */
    var fromSetup by mutableStateOf(false)

    /** Set when a wizard opened from onboarding closes; the onboarding flow consumes it. */
    var backToSetup by mutableStateOf(false)

    /** Open the wizard from a normal page. */
    fun open() {
        fromSetup = false
        wizard = true
    } //从设置页打开

    /** Open the wizard from the onboarding flow. */
    fun openFromSetup() {
        fromSetup = true
        wizard = true
    } //从引导页打开

    /** Close the wizard; a wizard started from onboarding flags the flow to continue. */
    fun close() {
        fromSetup = false
        wizard = false
    } //关闭向导

    /** Finish the wizard; a wizard started from onboarding asks that flow to resume. */
    fun finish() {
        if (fromSetup) backToSetup = true
        close()
    } //完成向导
}

/**
 * Preference wizard: model for the questionnaire, MBTI (pick or run ten AI questions), usage,
 * code and output style, ambiguity handling, an extra free text box and the AI summary.
 *
 * The page keeps one [PrefData] draft; nothing is written to Cfg until [save] runs, so backing out
 * halfway leaves the previously stored profile untouched.
 */
@Composable
fun PrefWizardScreen(onBack: () -> Unit, onDone: () -> Unit) {
    var step by remember { mutableIntStateOf(0) }
    // Draft copy: the questionnaire is edited freely, persistence happens only on finish.
    var draft by remember { mutableStateOf(UserPref.load()) }
    // Model profile used by the questionnaire, blank means follow the chat model.
    var profile by remember { mutableStateOf(Cfg.prefProfileId) }
    val answers = remember { mutableStateListOf<String>() }
    var questions by remember { mutableStateOf<List<MbtiQ>>(emptyList()) }
    var qIndex by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var tip by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    BackHandler(enabled = true) {
        // Step back inside the wizard first; at the first step the whole page closes
        if (step > 0) step-- else onBack()
    }

    /**
     * Ask the model for the ten questions and move the quiz back to the first one.
     * Blocks on IO; failures only set [tip] and leave the manual MBTI picker usable.
     */
    fun loadQuestions() {
        if (busy) return
        busy = true
        tip = ""
        scope.launch {
            val got = withContext(Dispatchers.IO) { UserPref.genQuestions() }
            busy = false
            if (got == null) {
                tip = b.ai.App.self.getString(R.string.pre_gen_fail)
                return@launch
            }
            questions = got
            answers.clear()
            qIndex = 0
        }
    } //生成测试题

    /**
     * Turn the finished quiz into a type: collect the picks, resolve them, drop the quiz state.
     * With fewer than half the questions answered we keep the user's manual choice instead.
     */
    fun submitQuiz() {
        if (answers.size * 2 < questions.size) {
            // Too many skipped questions, the result would be noise.
            questions = emptyList()
            answers.clear()
            tip = b.ai.App.self.getString(R.string.pre_quiz_short)
            return
        }
        draft = draft.copy(mbti = UserPref.mbtiOf(answers.toList()))
        questions = emptyList()
        answers.clear()
        qIndex = 0
    } //提交答卷

    /** Ask the model to compress the draft into one paragraph; keeps the current text on failure. */
    fun runSummary() {
        if (busy) return
        busy = true
        tip = ""
        scope.launch {
            val got = withContext(Dispatchers.IO) { UserPref.summarize(draft) }
            busy = false
            if (got == null) {
                tip = b.ai.App.self.getString(R.string.pre_sum_fail)
                return@launch
            }
            draft = draft.copy(summary = got)
        }
    } //AI 总结

    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().pageBg())
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            // Header: back arrow plus title, same shape as the other secondary screens.
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 18.dp, top = 8.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    Modifier
                        .liquidBg(RoundedCornerShape(9.dp))
                        .tap {
                            if (step > 0) step-- else onBack()
                        }
                        .padding(8.dp)
                ) {
                    IcBack(TextPrimary, 15.dp)
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    stringResource(R.string.pre_title),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary
                )
            }
            if (step < PREF_LAST) {
                Text(
                    stringResource(R.string.pre_step_fmt, step + 1, PREF_LAST),
                    fontSize = 11.sp,
                    color = TextSecondary,
                    modifier = Modifier.padding(start = 18.dp, bottom = 6.dp)
                )
            }

            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    val fwd = targetState >= initialState
                    (
                        slideInHorizontally(
                            animationSpec = spring(dampingRatio = 0.88f, stiffness = 420f),
                            initialOffsetX = { w -> if (fwd) w else -w }
                        ) + fadeIn(tween(160))
                    ).togetherWith(
                        slideOutHorizontally(
                            animationSpec = tween(200),
                            targetOffsetX = { w -> if (fwd) -w else w }
                        ) + fadeOut(tween(140))
                    )
                },
                label = "prefStep",
                modifier = Modifier.weight(1f)
            ) { s ->
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(glassScrollState())
                        .padding(horizontal = 16.dp)
                ) {
                    when (s) {
                        0 -> StepModel(profile) { profile = it }
                        1 -> StepMbti(
                            draft = draft,
                            onDraft = { draft = it },
                            questions = questions,
                            qIndex = qIndex,
                            busy = busy,
                            onAsk = { loadQuestions() },
                            onPick = { dim ->
                                if (qIndex < questions.lastIndex) {
                                    answers.add(dim)
                                    qIndex++
                                } else {
                                    answers.add(dim)
                                    submitQuiz()
                                }
                            },
                            // Stepping back removes the stored answer of the current question.
                            onPrev = {
                                if (qIndex > 0) {
                                    qIndex--
                                    if (answers.size > qIndex) answers.removeAt(qIndex)
                                }
                            }
                        )
                        2 -> StepUses(draft) { draft = it }
                        3 -> StepStyle(draft) { draft = it }
                        4 -> StepSummary(
                            draft = draft,
                            onDraft = { draft = it },
                            busy = busy,
                            onGen = { runSummary() },
                            tip = tip
                        )
                        else -> StepDone(draft)
                    }
                    Spacer(Modifier.height(20.dp))
                }
            }

            if (step < PREF_LAST) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (step > 0) {
                        GhostButton(stringResource(R.string.pre_prev)) { step-- }
                        Spacer(Modifier.width(10.dp))
                    }
                    PrimaryButton(
                        text = if (step == PREF_LAST - 1) stringResource(R.string.pre_save)
                        else stringResource(R.string.pre_next),
                        enabled = !busy
                    ) {
                        if (step == PREF_LAST - 1) {
                            // Persist everything at once, then flip the flags the gate reads.
                            UserPref.save(draft)
                            Cfg.prefProfileId = profile
                            Cfg.prefDone = true
                            Cfg.prefNever = false
                            step = PREF_LAST
                        } else {
                            step++
                        }
                    }
                }
            } else {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    PrimaryButton(
                        text = stringResource(R.string.pre_finish),
                        modifier = Modifier.fillMaxWidth()
                    ) { onDone() }
                }
            }
        }
    }
} //偏好引导页

@Composable
private fun StepModel(profile: String, onPick: (String) -> Unit) {
    val list = Profiles.list
    SectionTitle(stringResource(R.string.pre_model_t), stringResource(R.string.pre_model_d))
    CardBox {
        Text(
            stringResource(R.string.pre_model_note),
            fontSize = 11.sp,
            color = TextSecondary
        )
        Spacer(Modifier.height(8.dp))
        // Blank id stands for "follow the chat model", which is also the default.
        SelectField(
            label = stringResource(R.string.pre_model_t),
            value = list.firstOrNull { it.id == profile }?.label ?: stringResource(R.string.pre_model_follow),
            options = listOf("") + list.map { it.id },
            optionLabel = { id -> if (id.isBlank()) stringResource(R.string.pre_model_follow) else (list.firstOrNull { it.id == id }?.label ?: id) },
            isSelected = { it == profile },
            onSelect = { onPick(it) }
        )
        if (list.isEmpty()) {
            Spacer(Modifier.height(6.dp))
            Text(stringResource(R.string.pre_model_empty), fontSize = 10.sp, color = TextSecondary)
        }
    }
} //选择问卷模型

@Composable
private fun StepMbti(
    draft: PrefData,
    onDraft: (PrefData) -> Unit,
    questions: List<MbtiQ>,
    qIndex: Int,
    busy: Boolean,
    onAsk: () -> Unit,
    onPick: (String) -> Unit,
    onPrev: () -> Unit
) {
    SectionTitle(stringResource(R.string.pre_mbti_t), stringResource(R.string.pre_mbti_d))
    CardBox {
        // Manual picker stays available even while the quiz runs, so a failed request is survivable.
        SelectField(
            label = stringResource(R.string.pre_mbti_t),
            value = draft.mbti.ifBlank { stringResource(R.string.pre_mbti_none) },
            options = listOf("") + UserPref.MBTI,
            optionLabel = { if (it.isBlank()) stringResource(R.string.pre_mbti_none) else it },
            isSelected = { it == draft.mbti },
            onSelect = { onDraft(draft.copy(mbti = it)) }
        )
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            GhostButton(
                if (busy) stringResource(R.string.pre_quiz_running) else stringResource(R.string.pre_quiz_start),
                modifier = Modifier.height(38.dp)
            ) { onAsk() }
        }
        Spacer(Modifier.height(6.dp))
        Text(stringResource(R.string.pre_quiz_note), fontSize = 10.sp, color = TextSecondary)

        if (questions.isNotEmpty() && qIndex < questions.size) {
            val q = questions[qIndex]
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(R.string.pre_quiz_progress, qIndex + 1, questions.size),
                fontSize = 10.sp,
                color = TextSecondary
            )
            Spacer(Modifier.height(6.dp))
            Text(q.q, fontSize = 14.sp, color = TextPrimary, lineHeight = 20.sp)
            Spacer(Modifier.height(8.dp))
            QuizOption(q.a) { onPick(q.aDim) }
            Spacer(Modifier.height(8.dp))
            QuizOption(q.b) { onPick(q.bDim) }
            if (qIndex > 0) {
                Spacer(Modifier.height(10.dp))
                // Going back drops the previous pick so the answer list stays aligned with qIndex.
                GhostButton(stringResource(R.string.pre_prev), modifier = Modifier.height(36.dp)) { onPrev() }
            }
        }
    }
} //MBTI 步骤

/** One tappable quiz answer: a full width rounded row, same look as the settings choice rows. */
@Composable
private fun QuizOption(text: String, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .liquidBg(RoundedCornerShape(12.dp), tint = SurfaceMuted, gate = 0.dp)
            .tap { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(text, fontSize = 13.sp, color = TextPrimary)
    }
} //单个选项

@Composable
private fun StepUses(draft: PrefData, onDraft: (PrefData) -> Unit) {
    SectionTitle(stringResource(R.string.pre_use_t), stringResource(R.string.pre_use_d))
    CardBox {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            USE_ROWS.forEach { (key, res) ->
                val on = key in draft.uses
                PrefChip(stringResource(res), on) {
                    onDraft(draft.copy(uses = if (on) draft.uses - key else draft.uses + key))
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(stringResource(R.string.pre_use_note), fontSize = 10.sp, color = TextSecondary)
    }
} //用途步骤

@Composable
private fun StepStyle(draft: PrefData, onDraft: (PrefData) -> Unit) {
    SectionTitle(stringResource(R.string.pre_code_t), stringResource(R.string.pre_code_d))
    CardBox {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CODE_ROWS.forEach { (key, res) ->
                val on = key in draft.code
                PrefChip(stringResource(res), on) {
                    onDraft(draft.copy(code = if (on) draft.code - key else draft.code + key))
                }
            }
        }
    }
    Spacer(Modifier.height(14.dp))
    SectionTitle(stringResource(R.string.pre_style_t), stringResource(R.string.pre_style_d))
    CardBox {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            STYLE_ROWS.forEach { (key, res) ->
                PrefChip(stringResource(res), draft.style == key) {
                    onDraft(draft.copy(style = if (draft.style == key) "" else key))
                }
            }
        }
    }
    Spacer(Modifier.height(14.dp))
    SectionTitle(stringResource(R.string.pre_ask_t), stringResource(R.string.pre_ask_d))
    CardBox {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ASK_ROWS.forEach { (key, res) ->
                PrefChip(stringResource(res), draft.ask == key) {
                    onDraft(draft.copy(ask = if (draft.ask == key) "" else key))
                }
            }
        }
    }
} //代码与风格步骤

@Composable
private fun StepSummary(
    draft: PrefData,
    onDraft: (PrefData) -> Unit,
    busy: Boolean,
    onGen: () -> Unit,
    tip: String
) {
    SectionTitle(stringResource(R.string.pre_extra_t), stringResource(R.string.pre_extra_d))
    CardBox {
        Field(
            label = stringResource(R.string.pre_extra_t),
            value = draft.extra,
            onValueChange = { if (it.length <= 500) onDraft(draft.copy(extra = it)) },
            placeholder = stringResource(R.string.pre_extra_ph),
            singleLine = false,
            minLines = 3
        )
        Text(
            "${draft.extra.length} / 500",
            fontSize = 10.sp,
            color = TextSecondary,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            textAlign = TextAlign.End
        )
    }
    Spacer(Modifier.height(14.dp))
    SectionTitle(stringResource(R.string.pre_sum_t), stringResource(R.string.pre_sum_d))
    CardBox {
        Text(
            draft.summary.ifBlank { stringResource(R.string.pre_sum_none) },
            fontSize = 12.sp,
            color = if (draft.summary.isBlank()) TextSecondary else TextPrimary,
            lineHeight = 19.sp
        )
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            GhostButton(
                if (busy) stringResource(R.string.pre_sum_running) else stringResource(R.string.pre_sum_gen),
                modifier = Modifier.height(38.dp)
            ) { onGen() }
            Spacer(Modifier.width(10.dp))
            if (draft.summary.isNotBlank()) {
                GhostButton(stringResource(R.string.pre_sum_edit), modifier = Modifier.height(38.dp)) {
                    // Manual editing is the fallback when the model is unavailable.
                    onDraft(draft.copy(summary = ""))
                }
            }
        }
        if (tip.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(tip, fontSize = 10.sp, color = TextSecondary)
        }
    }
} //补充与总结步骤

@Composable
private fun StepDone(draft: PrefData) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Small tick badge, then the headline: the whole point of the last step is closure.
        Box(
            Modifier
                .size(64.dp)
                .liquidBg(RoundedCornerShape(50), tint = AccentBlueSoft, gate = 0.dp),
            contentAlignment = Alignment.Center
        ) { IcTick(AccentBlue, 26.dp, 2.4.dp) }
        Spacer(Modifier.height(16.dp))
        Text(
            stringResource(R.string.pre_done_t),
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.pre_done_d),
            fontSize = 12.sp,
            color = TextSecondary,
            textAlign = TextAlign.Center,
            lineHeight = 19.sp
        )
        if (draft.mbti.isNotBlank()) {
            Spacer(Modifier.height(14.dp))
            Text(draft.mbti, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = AccentBlue)
        }
    }
} //完成页

/** One selectable chip used by every multi and single choice group in the wizard. */
@Composable
private fun PrefChip(label: String, on: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .liquidBg(RoundedCornerShape(50), tint = if (on) AccentBlueSoft else SurfaceWhite, gate = 0.dp)
            .tap { onClick() }
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(label, fontSize = 12.sp, color = if (on) AccentBlue else TextSecondary)
    }
} //偏好芯片

/** Cold start prompt: offered once the model works and no profile exists yet. */
@Composable
fun PrefAskDialog(onLater: (never: Boolean) -> Unit, onStart: () -> Unit) {
    var never by remember { mutableStateOf(false) }
    BackHandler { onLater(never) }
    ScrimCard(onDismiss = { onLater(never) }) {
        Text(
            stringResource(R.string.pre_ask_title),
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary
        )
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(R.string.pre_ask_body),
            fontSize = 12.sp,
            color = TextSecondary,
            lineHeight = 19.sp
        )
        Spacer(Modifier.height(14.dp))
        Row(
            Modifier.fillMaxWidth().tap { never = !never },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(15.dp)
                    .liquidBg(RoundedCornerShape(5.dp), tint = if (never) AccentBlue else SurfaceMuted),
                contentAlignment = Alignment.Center
            ) { if (never) IcTick(SurfaceWhite, 9.dp) }
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.pre_ask_never), fontSize = 11.sp, color = TextSecondary)
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            GhostButton(stringResource(R.string.pre_ask_later)) { onLater(never) }
            Spacer(Modifier.width(10.dp))
            PrimaryButton(stringResource(R.string.pre_ask_go)) { onStart() }
        }
    }
} //冷启动询问卡

/** Stable key to string resource pairs for the usage question. */
private val USE_ROWS = listOf(
    UserPref.USE_CODE to R.string.pre_use_code,
    UserPref.USE_OPS to R.string.pre_use_ops,
    UserPref.USE_RP to R.string.pre_use_rp,
    UserPref.USE_WRITE to R.string.pre_use_write,
    UserPref.USE_STUDY to R.string.pre_use_study,
    UserPref.USE_LIFE to R.string.pre_use_life
)

/** Stable key to string resource pairs for the coding comment question. */
private val CODE_ROWS = listOf(
    UserPref.CODE_NONE to R.string.pre_code_none,
    UserPref.CODE_WHY to R.string.pre_code_why,
    UserPref.CODE_DOC to R.string.pre_code_doc
)

/** Stable key to string resource pairs for the output style question. */
private val STYLE_ROWS = listOf(
    UserPref.STYLE_TERSE to R.string.pre_style_terse,
    UserPref.STYLE_DETAIL to R.string.pre_style_detail,
    UserPref.STYLE_STEP to R.string.pre_style_step
)

/** Stable key to string resource pairs for the ambiguity question. */
private val ASK_ROWS = listOf(
    UserPref.ASK_ALWAYS to R.string.pre_ask_always,
    UserPref.ASK_SELF to R.string.pre_ask_self,
    UserPref.ASK_MIX to R.string.pre_ask_mix
)