package com.wkwt.app.features.core

/**
 * wkwt 精简白名单。
 *
 * 只保留四个分类：聊天 / 朋友圈 / 界面美化 / 个人资料。
 * 界面美化整类保留（含 dev 新增的美化首页、侧滑面板、导航栏美化等）。
 * 聊天分类收窄到指定功能；API 分类是基础设施，除少数实体功能外全保留。
 *
 * 过滤作用在 FeaturesProvider.ALL_FEATURES 之上，源码全部保留（交叉引用不破），
 * 只是启动与设置页不再挂载/展示被裁掉的功能。
 */
object WkwtWhitelist {

    /** 整类保留的分类。beautify 整类含所有美化功能。 */
    private val KEPT_CATEGORIES: Set<String> = setOf(
        FeatureCategoryIds.MOMENTS,
        FeatureCategoryIds.BEAUTIFY,
        FeatureCategoryIds.PROFILE,
    )

    /** 聊天分类下保留的 technicalId，其余聊天功能丢弃。 */
    private val CHAT_KEPT_IDS: Set<String> = setOf(
        "对话分组",
        "对话归拢",
        "语音面板",
        "表情面板",
        "伪造聊天记录消息",
        "引用消息直达",
        "左划对话菜单",
        "防撤回",
    )

    /** API 分类里语义属于其他分类、需要单独剔除的实体功能。 */
    private val API_DROPPED_IDS: Set<String> = setOf(
        "隐藏联系人通知抑制",
        "屏蔽群聊@所有人",
        "显示群成员实名全字",
        "预见性返回动画",
        "脚本 Hook 服务",
    )

    /** 额外保留的实体功能：分类不在白名单内，但明确加入。 */
    private val EXTRA_KEPT_IDS: Set<String> = setOf(
        "二维码扫描记录",
        "移除二维码扫描限制",
    )

    /** 额外剔除的功能：分类在白名单内，但明确不要。 */
    private val EXTRA_DROPPED_IDS: Set<String> = setOf(
        "美化首页",
    )

    /** 判断一个功能是否保留。 */
    fun keep(technicalId: String, categoryIds: Collection<String>): Boolean {
        if (categoryIds.isEmpty()) return false
        if (technicalId in EXTRA_DROPPED_IDS) return false
        if (technicalId in EXTRA_KEPT_IDS) return true
        if (FeatureCategoryIds.API in categoryIds) return technicalId !in API_DROPPED_IDS
        // 任何带 beautify 分类的功能都保留，涵盖多分类的 DPI 修改/圆角头像/美化对话列表/自定义消息气泡。
        if (FeatureCategoryIds.BEAUTIFY in categoryIds) return true
        if (categoryIds.all { it in KEPT_CATEGORIES }) return true
        if (categoryIds.all { it == FeatureCategoryIds.CHAT }) return technicalId in CHAT_KEPT_IDS
        return false
    }

    /** 被裁掉的功能不进入启动与设置列表。 */
    fun filterAll(): List<BaseFeature> =
        FeaturesProvider.ALL_FEATURES.filter { keep(it.technicalId, it.categoryIds) }
}
