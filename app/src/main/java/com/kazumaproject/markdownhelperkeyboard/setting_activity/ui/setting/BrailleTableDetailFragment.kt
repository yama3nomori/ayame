package com.kazumaproject.markdownhelperkeyboard.setting_activity.ui.setting

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.kazumaproject.core.domain.braille.BrailleTable
import com.kazumaproject.markdownhelperkeyboard.R

class BrailleTableDetailFragment : Fragment() {

    companion object {
        const val ARG_MODE = "braille_table_mode"
        const val ARG_CLOSE_ON_BACK = "close_on_back"
        const val MODE_JAPANESE = "japanese"
        const val MODE_ENGLISH = "english"
        const val MODE_NUMBER = "number"
    }

    private sealed class TableListItem {
        data class Header(val title: String) : TableListItem()
        data class Entry(
            val label: String,
            val dotsText: String,
            val glyph: String,
            val spokenDescription: String
        ) : TableListItem()
    }

    private var recyclerView: RecyclerView? = null
    private var closeOnBack: Boolean = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(R.layout.fragment_braille_gesture_list, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val mode = arguments?.getString(ARG_MODE) ?: MODE_JAPANESE
        closeOnBack = arguments?.getBoolean(ARG_CLOSE_ON_BACK, false) == true

        val titleRes = when (mode) {
            MODE_ENGLISH -> R.string.braille_table_detail_title_english
            MODE_NUMBER -> R.string.braille_table_detail_title_number
            else -> R.string.braille_table_detail_title_japanese
        }
        (activity as? AppCompatActivity)?.supportActionBar?.setTitle(titleRes)

        val items = when (mode) {
            MODE_ENGLISH -> buildEnglishItems()
            MODE_NUMBER -> buildNumberItems()
            else -> buildJapaneseItems()
        }

        recyclerView = view.findViewById<RecyclerView>(R.id.braille_gesture_recycler_view).apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = BrailleTableDetailAdapter(items)
        }

        val closeContainer = view.findViewById<View>(R.id.braille_gesture_close_container)
        val closeButton = view.findViewById<Button>(R.id.braille_gesture_close_button)
        if (closeOnBack) {
            closeContainer.visibility = View.VISIBLE
            closeButton.setOnClickListener {
                requireActivity().finish()
            }
            requireActivity().findViewById<View>(R.id.nav_view)?.visibility = View.GONE
        } else {
            closeContainer.visibility = View.GONE
        }
    }

    override fun onDestroyView() {
        recyclerView?.adapter = null
        recyclerView = null
        super.onDestroyView()
    }

    private fun buildJapaneseItems(): List<TableListItem> {
        val items = mutableListOf<TableListItem>()

        items.add(TableListItem.Header(getString(R.string.braille_table_section_mode_switch)))
        items.add(
            singleEntry(
                label = "数字モードへ切替（数符）",
                spokenLabel = "数字モードへ切替、数符",
                code = BrailleTable.CODE_NUMBER_PREFIX
            )
        )
        items.add(
            singleEntry(
                label = "英語モードへ切替（外字符）",
                spokenLabel = "英語モードへ切替、外字符",
                code = BrailleTable.CODE_FOREIGN_PREFIX
            )
        )

        items.add(TableListItem.Header(getString(R.string.braille_table_section_ja_prefixes)))
        items.add(singleEntry("濁点符（が・ざ・だ・ば・ゔ）", "濁点符", BrailleTable.CODE_DAKUTEN))
        items.add(singleEntry("半濁点符（ぱ行）", "半濁点符", BrailleTable.CODE_HANDAKUTEN))
        items.add(singleEntry("拗音符（きゃ・いぇ・すぃ・てぃ等）", "拗音符", BrailleTable.CODE_YOUON))
        items.add(
            singleEntry(
                "拗濁音符・小書き（ぎゃ・ずぃ・でぃ・ぁぃぅぇぉゃゅょ）",
                "拗濁音符、小書き",
                BrailleTable.CODE_YOU_DAKUTEN
            )
        )
        items.add(
            singleEntry(
                "拗半濁音符（ぴゃ・てゅ・ふゃ・ふゅ・ふょ）",
                "拗半濁音符",
                BrailleTable.CODE_YOU_HANDAKUTEN
            )
        )
        items.add(
            singleEntry(
                "特殊音符（うぁ〜うぉ・くぁ〜くぉ・つぁ〜つぉ・とぅ・ふぁ〜ふぉ）",
                "特殊音符、うぃ・うぇ・ふぁ等",
                BrailleTable.CODE_SPECIAL_YOUON
            )
        )
        items.add(
            singleEntry(
                "特殊濁音符（ぐぁ〜ぐぉ・どぅ・ゔぁ〜ゔぉ）",
                "特殊濁音符、ゔぁ・ぐぁ・どぅ等",
                BrailleTable.CODE_SPECIAL_YOU_DAKUTEN
            )
        )
        items.add(
            singleEntry(
                "特殊拗濁音符（でゅ・ゔゃ・ゔゅ・ゔょ）",
                "特殊拗濁音符、でゅ・ゔゅ等",
                BrailleTable.CODE_YOU_SPECIAL_DAKUTEN
            )
        )

        val jaSymbolNames = mapOf(
            "ー" to "長音符",
            "っ" to "促音符（小さいつ）",
            "！" to "感嘆符",
            "；" to "セミコロン",
            "－" to "ハイフン・マイナス",
            "＝" to "イコール",
            "、" to "読点",
            "。" to "句点",
            "？" to "疑問符",
            "・" to "中点",
            "＿" to "アンダースコア",
            "「" to "始めかぎ括弧",
            "」" to "終わりかぎ括弧",
            "『" to "始め二重かぎ括弧",
            "』" to "終わり二重かぎ括弧",
            "（" to "始め丸括弧",
            "）" to "終わり丸括弧",
            "【" to "始めすみ付き括弧",
            "】" to "終わりすみ付き括弧",
            "［" to "始め角括弧",
            "］" to "終わり角括弧",
            "＜" to "小なり",
            "＞" to "大なり",
            "〜" to "波ダッシュ",
            "…" to "三点リーダー",
            "：" to "コロン",
            "＋" to "プラス",
            "×" to "掛ける",
            "÷" to "割る",
            "／" to "スラッシュ",
            "＠" to "アットマーク",
            "＃" to "シャープ",
            "％" to "パーセント",
            "＆" to "アンド",
            "＊" to "アスタリスク",
            "￥" to "円記号",
            "’" to "シングルクォート",
            "”" to "ダブルクォート"
        )

        val basicSymbols = BrailleTable.JAPANESE_KANA_MAP.entries.filter { (code, ch) ->
            code <= 63 && ch in jaSymbolNames
        }
        val extendedSymbols = BrailleTable.JAPANESE_KANA_MAP.entries.filter { (code, ch) ->
            code > 63 && ch in jaSymbolNames
        }

        items.add(TableListItem.Header(getString(R.string.braille_table_section_ja_basic_symbols)))
        for ((code, ch) in basicSymbols) {
            val name = jaSymbolNames[ch] ?: ch
            items.add(singleEntry("$name（$ch）", name, code))
        }

        items.add(TableListItem.Header(getString(R.string.braille_table_section_ja_ext_symbols)))
        for ((code, ch) in extendedSymbols) {
            val name = jaSymbolNames[ch] ?: ch
            items.add(singleEntry("$name（$ch）", name, code))
        }

        return items
    }

    private fun buildEnglishItems(): List<TableListItem> {
        val items = mutableListOf<TableListItem>()

        items.add(TableListItem.Header(getString(R.string.braille_table_section_en_mode_and_caps)))
        items.add(
            singleEntry(
                label = "日本語モードへ切替",
                spokenLabel = "日本語モードへ切替",
                code = BrailleTable.CODE_EN_JAPANESE_MODE
            )
        )
        items.add(
            singleEntry(
                label = "キャプス（次の1文字を大文字）",
                spokenLabel = "キャプス、次の1文字を大文字",
                code = BrailleTable.CODE_EN_CAPS
            )
        )
        val capsLockDots =
            "${formatDots(BrailleTable.CODE_EN_CAPS_LOCK_ON)} または ${formatTwoCellDots(BrailleTable.CODE_EN_CAPS, BrailleTable.CODE_EN_CAPS)}"
        val capsLockGlyph =
            "${toBrailleGlyph(BrailleTable.CODE_EN_CAPS_LOCK_ON)} / ${toBrailleGlyph(BrailleTable.CODE_EN_CAPS)}${toBrailleGlyph(BrailleTable.CODE_EN_CAPS)}"
        items.add(
            TableListItem.Entry(
                label = "キャプスロックオン（連続大文字）",
                dotsText = capsLockDots,
                glyph = capsLockGlyph,
                spokenDescription = "キャプスロックオン、${formatDots(BrailleTable.CODE_EN_CAPS_LOCK_ON)}、または ${formatDots(BrailleTable.CODE_EN_CAPS)} を2回"
            )
        )
        items.add(
            singleEntry(
                label = "キャプスロックオフ（小文字へ戻す）",
                spokenLabel = "キャプスロックオフ",
                code = BrailleTable.CODE_EN_CAPS_LOCK_OFF
            )
        )

        val enSymbolNames = mapOf(
            "," to "コンマ",
            "." to "ピリオド",
            ";" to "セミコロン",
            "!" to "感嘆符",
            "@" to "アットマーク",
            "#" to "シャープ",
            "\\" to "バックスラッシュ・円記号",
            "$" to "ドル記号",
            "%" to "パーセント",
            "&" to "アンパサンド",
            "*" to "アスタリスク",
            "|" to "縦線・パイプ",
            "+" to "プラス",
            "-" to "ハイフン・マイナス",
            "/" to "スラッシュ",
            "\"" to "ダブルクォーテーション",
            "'" to "アポストロフィ",
            "^" to "ハット記号",
            "(" to "開き丸括弧",
            ")" to "閉じ丸括弧",
            "[" to "開き角括弧",
            "]" to "閉じ角括弧",
            "{" to "開き波括弧",
            "}" to "閉じ波括弧",
            ":" to "コロン",
            "?" to "疑問符",
            "`" to "バッククォート",
            "_" to "アンダースコア",
            "~" to "チルダ",
            "=" to "イコール",
            "<" to "小なり",
            ">" to "大なり"
        )

        items.add(TableListItem.Header(getString(R.string.braille_table_section_one_cell_symbols)))
        for ((code, ch) in BrailleTable.ENGLISH_MAP) {
            if (ch.length == 1 && ch[0] in 'a'..'z') continue
            val name = enSymbolNames[ch] ?: ch
            items.add(singleEntry("$name（$ch）", name, code))
        }

        items.add(TableListItem.Header(getString(R.string.braille_table_section_two_cell_symbols)))
        for ((code, ch) in BrailleTable.ENGLISH_DOT5_MAP) {
            val name = enSymbolNames[ch] ?: ch
            items.add(twoCellEntry("$name（$ch）", name, BrailleTable.CODE_EN_DOT5_PREFIX, code))
        }
        items.add(
            twoCellEntry(
                label = "イコール（=）",
                spokenLabel = "イコール",
                firstCode = BrailleTable.CODE_EN_EQUALS_PREFIX,
                secondCode = BrailleTable.CODE_EN_EQUALS_PREFIX
            )
        )
        items.add(
            twoCellEntry(
                label = "小なり（<）",
                spokenLabel = "小なり",
                firstCode = BrailleTable.CODE_EN_LESS_PREFIX,
                secondCode = BrailleTable.CODE_EN_LESS_PREFIX
            )
        )
        items.add(
            twoCellEntry(
                label = "大なり（>）",
                spokenLabel = "大なり",
                firstCode = BrailleTable.CODE_EN_GREATER_PREFIX,
                secondCode = BrailleTable.CODE_EN_GREATER_PREFIX
            )
        )

        return items
    }

    private fun buildNumberItems(): List<TableListItem> {
        val items = mutableListOf<TableListItem>()

        items.add(TableListItem.Header(getString(R.string.braille_table_section_mode_switch)))
        items.add(
            TableListItem.Entry(
                label = "入力モード切替（日本語 / 英語 / 数字）",
                dotsText = getString(R.string.braille_table_number_mode_switch_hint),
                glyph = "",
                spokenDescription = "入力モード切替、${getString(R.string.braille_table_number_mode_switch_hint)}"
            )
        )

        val numOneCellNames = mapOf(
            "." to "小数点",
            "," to "位取り点・コンマ",
            "+" to "足す・正符号",
            "-" to "引く・負符号",
            "/" to "分数線",
            "*" to "乗算アスタリスク",
            "^" to "累乗・べき乗",
            "√" to "根号・ルート",
            "(" to "開き丸括弧",
            ")" to "閉じ丸括弧",
            "[" to "開き角括弧・大括弧",
            "]" to "閉じ角括弧・大括弧",
            "|" to "絶対値・縦線",
            "!" to "階乗"
        )

        items.add(TableListItem.Header(getString(R.string.braille_table_section_one_cell_symbols)))
        for ((code, ch) in BrailleTable.NUMBER_MAP) {
            if (ch.length == 1 && ch[0] in '0'..'9') continue
            val name = numOneCellNames[ch] ?: ch
            items.add(singleEntry("$name（$ch）", name, code))
        }

        val dot5Names = mapOf(
            "×" to "掛ける",
            "÷" to "割る",
            ":" to "比の記号・コロン",
            "±" to "プラスマイナス",
            "∓" to "マイナスプラス",
            "・" to "積の中点",
            "{" to "開き中括弧",
            "}" to "閉じ中括弧",
            "~" to "チルダ・範囲",
            "∞" to "無限大"
        )
        items.add(TableListItem.Header(getString(R.string.braille_table_section_num_dot5)))
        for ((code, ch) in BrailleTable.NUMBER_DOT5_MAP) {
            val name = dot5Names[ch] ?: ch
            items.add(twoCellEntry("$name（$ch）", name, BrailleTable.CODE_NUM_DOT5_PREFIX, code))
        }

        val equalsNames = mapOf(
            "=" to "等号",
            "≠" to "ノットイコール",
            "≒" to "ニアリーイコール",
            "≡" to "合同・恒等",
            "→" to "右矢印・反応式",
            "←" to "左矢印",
            "⇄" to "可逆反応・両方向矢印"
        )
        items.add(TableListItem.Header(getString(R.string.braille_table_section_num_equals)))
        for ((code, ch) in BrailleTable.NUMBER_EQUALS_MAP) {
            val name = equalsNames[ch] ?: ch
            items.add(twoCellEntry("$name（$ch）", name, BrailleTable.CODE_NUM_EQUALS_PREFIX, code))
        }

        val dot4Names = mapOf(
            "<" to "小なり",
            ">" to "大なり",
            "≦" to "小なりイコール",
            "≧" to "大なりイコール",
            "∠" to "角",
            "△" to "三角形",
            "⊥" to "垂直",
            "∥" to "平行",
            "∽" to "相似",
            "∴" to "ゆえに",
            "∵" to "なぜならば"
        )
        items.add(TableListItem.Header(getString(R.string.braille_table_section_num_dot4)))
        for ((code, ch) in BrailleTable.NUMBER_DOT4_MAP) {
            val name = dot4Names[ch] ?: ch
            items.add(twoCellEntry("$name（$ch）", name, BrailleTable.CODE_NUM_DOT4_PREFIX, code))
        }

        val unitNames = mapOf(
            "%" to "パーセント",
            "‰" to "パーミル",
            "°" to "度・角度",
            "℃" to "摂氏・度シー",
            "′" to "分・プライム",
            "″" to "秒・ダブルプライム",
            "#" to "番号記号・シャープ",
            "$" to "ドル",
            "¥" to "円記号"
        )
        items.add(TableListItem.Header(getString(R.string.braille_table_section_num_unit)))
        for ((code, ch) in BrailleTable.NUMBER_UNIT_MAP) {
            val name = unitNames[ch] ?: ch
            items.add(twoCellEntry("$name（$ch）", name, BrailleTable.CODE_NUM_UNIT_PREFIX, code))
        }

        val greekNames = mapOf(
            "α" to "アルファ",
            "β" to "ベータ",
            "γ" to "ガンマ",
            "Δ" to "デルタ",
            "ε" to "イプシロン",
            "ζ" to "ゼータ",
            "η" to "イータ",
            "θ" to "シータ",
            "ι" to "イオタ",
            "κ" to "カッパ",
            "λ" to "ラムダ",
            "μ" to "マイクロ・ミュー",
            "ν" to "ニュー",
            "ξ" to "クサイ",
            "ο" to "オミクロン",
            "π" to "パイ",
            "ρ" to "ロー",
            "σ" to "シグマ",
            "τ" to "タウ",
            "υ" to "ウプシロン",
            "φ" to "ファイ",
            "χ" to "カイ",
            "ψ" to "プサイ",
            "Ω" to "オーム・オメガ"
        )
        items.add(TableListItem.Header(getString(R.string.braille_table_section_num_greek)))
        for ((code, ch) in BrailleTable.NUMBER_GREEK_MAP) {
            val name = greekNames[ch] ?: ch
            items.add(twoCellEntry("$name（$ch）", name, BrailleTable.CODE_NUM_GREEK_PREFIX, code))
        }

        return items
    }

    private fun singleEntry(label: String, spokenLabel: String, code: Int): TableListItem.Entry {
        val dots = formatDots(code)
        return TableListItem.Entry(
            label = label,
            dotsText = dots,
            glyph = toBrailleGlyph(code),
            spokenDescription = "$spokenLabel、$dots"
        )
    }

    private fun twoCellEntry(
        label: String,
        spokenLabel: String,
        firstCode: Int,
        secondCode: Int
    ): TableListItem.Entry {
        val firstDots = formatDots(firstCode)
        val secondDots = formatDots(secondCode)
        return TableListItem.Entry(
            label = label,
            dotsText = "$firstDots → $secondDots",
            glyph = "${toBrailleGlyph(firstCode)}${toBrailleGlyph(secondCode)}",
            spokenDescription = "$spokenLabel、1マス目 $firstDots、2マス目 $secondDots"
        )
    }

    private fun formatDots(code: Int): String {
        val dots = mutableListOf<Int>()
        for (i in 0 until 8) {
            if ((code and (1 shl i)) != 0) {
                dots.add(i + 1)
            }
        }
        return if (dots.isEmpty()) "点なし" else "${dots.joinToString("・")} の点"
    }

    private fun formatTwoCellDots(firstCode: Int, secondCode: Int): String {
        return "${formatDots(firstCode)} → ${formatDots(secondCode)}"
    }

    private fun toBrailleGlyph(code: Int): String {
        return (0x2800 + code).toChar().toString()
    }

    private class BrailleTableDetailAdapter(
        private val items: List<TableListItem>
    ) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

        companion object {
            private const val TYPE_HEADER = 0
            private const val TYPE_ENTRY = 1
        }

        class HeaderViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val title: TextView = view.findViewById(R.id.braille_gesture_header_title)
        }

        class EntryViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val label: TextView = view.findViewById(R.id.braille_table_entry_label)
            val dots: TextView = view.findViewById(R.id.braille_table_entry_dots)
            val glyph: TextView = view.findViewById(R.id.braille_table_entry_glyph)
        }

        override fun getItemViewType(position: Int): Int {
            return when (items[position]) {
                is TableListItem.Header -> TYPE_HEADER
                is TableListItem.Entry -> TYPE_ENTRY
            }
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val inflater = LayoutInflater.from(parent.context)
            return when (viewType) {
                TYPE_HEADER -> HeaderViewHolder(
                    inflater.inflate(R.layout.item_braille_gesture_header, parent, false)
                )
                else -> EntryViewHolder(
                    inflater.inflate(R.layout.item_braille_table_entry, parent, false)
                )
            }
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            when (val item = items[position]) {
                is TableListItem.Header -> {
                    (holder as HeaderViewHolder).title.text = item.title
                }
                is TableListItem.Entry -> {
                    val entryHolder = holder as EntryViewHolder
                    entryHolder.label.text = item.label
                    entryHolder.dots.text = item.dotsText
                    entryHolder.glyph.text = item.glyph
                    entryHolder.glyph.visibility = if (item.glyph.isEmpty()) View.GONE else View.VISIBLE
                    entryHolder.itemView.contentDescription = item.spokenDescription
                }
            }
        }

        override fun getItemCount(): Int = items.size
    }
}
