package com.wkwt.app.features

import com.google.devtools.ksp.KspExperimental
import com.google.devtools.ksp.getAllSuperTypes
import com.google.devtools.ksp.processing.CodeGenerator
import com.google.devtools.ksp.processing.Dependencies
import com.google.devtools.ksp.processing.KSPLogger
import com.google.devtools.ksp.processing.Resolver
import com.google.devtools.ksp.processing.SymbolProcessor
import com.google.devtools.ksp.processing.SymbolProcessorEnvironment
import com.google.devtools.ksp.processing.SymbolProcessorProvider
import com.google.devtools.ksp.symbol.ClassKind
import com.google.devtools.ksp.symbol.KSAnnotated
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSDeclaration
import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.FileSpec
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.ParameterizedTypeName.Companion.parameterizedBy
import com.squareup.kotlinpoet.PropertySpec
import com.squareup.kotlinpoet.TypeSpec
import com.squareup.kotlinpoet.ksp.toClassName
import com.squareup.kotlinpoet.ksp.writeTo

private const val PACKAGE_NAME = "com.wkwt.app"
private const val FEATURES_CORE_PACKAGE = "$PACKAGE_NAME.features.core"
private const val EXTENSIONS_PACKAGE = "$PACKAGE_NAME.extensions"
private const val BASE_FEATURE = "$FEATURES_CORE_PACKAGE.BaseFeature"
private const val EXTENSION_PACK = "$EXTENSIONS_PACKAGE.ExtensionPack"
private val DEX_DELEGATE_TYPES = setOf(
    "$PACKAGE_NAME.dex.dsl.DexClassDelegate",
    "$PACKAGE_NAME.dex.dsl.DexMethodDelegate",
    "$PACKAGE_NAME.dex.dsl.DexFieldDelegate",
    "$PACKAGE_NAME.dex.dsl.DexConstructorDelegate",
)

/** wkwt whitelist: qualified names kept in FeaturesProvider; dependencies are closed over. */
private val WKWT_KEPT_QUALIFIED_NAMES: Set<String> = setOf(
    "com.wkwt.app.features.api.core.EnvironmentHider",
    "com.wkwt.app.features.api.core.WeAppMsgApi",
    "com.wkwt.app.features.api.core.WeAuthApi",
    "com.wkwt.app.features.api.core.WeContactApi",
    "com.wkwt.app.features.api.core.WeContactLabelApi",
    "com.wkwt.app.features.api.core.WeConversationApi",
    "com.wkwt.app.features.api.core.WeDatabaseApi",
    "com.wkwt.app.features.api.core.WeDatabaseListenerApi",
    "com.wkwt.app.features.api.core.WeFavoriteApi",
    "com.wkwt.app.features.api.core.WeGroupApi",
    "com.wkwt.app.features.api.core.WeMessageApi",
    "com.wkwt.app.features.api.core.WePaymentApi",
    "com.wkwt.app.features.api.core.WeServiceApi",
    "com.wkwt.app.features.api.core.WeTextStatusApi",
    "com.wkwt.app.features.api.core.WeUnsafeApi",
    "com.wkwt.app.features.api.core.WeVfsApi",
    "com.wkwt.app.features.api.core.WeXmlParserApi",
    "com.wkwt.app.features.api.net.WeNetSceneApi",
    "com.wkwt.app.features.api.net.WePacketHelper",
    "com.wkwt.app.features.api.net.WeTransferApi",
    "com.wkwt.app.features.api.net.listener.WePacketDispatcher",
    "com.wkwt.app.features.api.ui.WeAlertDialogApi",
    "com.wkwt.app.features.api.ui.WeChatInputBarApi",
    "com.wkwt.app.features.api.ui.WeChatInputBarMenuApi",
    "com.wkwt.app.features.api.ui.WeChatMessageContextMenuApi",
    "com.wkwt.app.features.api.ui.WeChatMessageViewApi",
    "com.wkwt.app.features.api.ui.WeContactHeaderApi",
    "com.wkwt.app.features.api.ui.WeContactPrefsScreenApi",
    "com.wkwt.app.features.api.ui.WeConversationContextMenuApi",
    "com.wkwt.app.features.api.ui.WeConversationListViewApi",
    "com.wkwt.app.features.api.ui.WeCurrentConversationApi",
    "com.wkwt.app.features.api.ui.WeHomeScreenPopupMenuApi",
    "com.wkwt.app.features.api.ui.WeLauncherBackApi",
    "com.wkwt.app.features.api.ui.WeMainActivityBeautifyApi",
    "com.wkwt.app.features.api.ui.WeMomentsApi",
    "com.wkwt.app.features.api.ui.WeMomentsContextMenuApi",
    "com.wkwt.app.features.api.ui.WeNotificationAvatarApi",
    "com.wkwt.app.features.api.ui.WeSettingsInjector",
    "com.wkwt.app.features.api.ui.WeShortVideosShareMenuApi",
    "com.wkwt.app.features.api.ui.WeStartActivityApi",
    "com.wkwt.app.features.api.ui.WeViewTreeLifecycleProvider",
    "com.wkwt.app.features.api.ui.WeWebViewApi",
    "com.wkwt.app.features.items.beautify.AddMainScreenFab",
    "com.wkwt.app.features.items.beautify.ApplyDialogBackgroundBlur",
    "com.wkwt.app.features.items.beautify.ApplyGlobalBackground",
    "com.wkwt.app.features.items.beautify.BeautifyConversationList",
    "com.wkwt.app.features.items.beautify.BeautifyViewPressEffect",
    "com.wkwt.app.features.items.beautify.CenterProfileCard",
    "com.wkwt.app.features.items.beautify.CustomMessageBubbles",
    "com.wkwt.app.features.items.beautify.DisableChatBackgroundDimming",
    "com.wkwt.app.features.items.beautify.DisableHomeScreenRecentsPage",
    "com.wkwt.app.features.items.beautify.HideMeTabPageItems",
    "com.wkwt.app.features.items.beautify.HideOtherDevicesBanner",
    "com.wkwt.app.features.items.beautify.MonetEngine",
    "com.wkwt.app.features.items.beautify.Themes",
    "com.wkwt.app.features.items.beautify.home_screen_panel.HomeSidePanel",
    "com.wkwt.app.features.items.beautify.navigation_bar.BeautifyNavigationBar",
    "com.wkwt.app.features.items.chat.AntiMessageRecall",
    "com.wkwt.app.features.items.chat.BlockAtAllNotificationsRuntime",
    "com.wkwt.app.features.items.chat.ChatFooterHooks",
    "com.wkwt.app.features.items.chat.ConversationAggregation",
    "com.wkwt.app.features.items.chat.ConversationGrouping",
    "com.wkwt.app.features.items.chat.FabricateChatHistoryMessage",
    "com.wkwt.app.features.items.chat.QuotedMessageDirectJump",
    "com.wkwt.app.features.items.chat.StickerPanel",
    "com.wkwt.app.features.items.chat.SwipeConversationOperations",
    "com.wkwt.app.features.items.chat.VoicePanel",
    "com.wkwt.app.features.items.contacts.RoundAvatars",
    "com.wkwt.app.features.items.moments.AlwaysShowInteractionEntry",
    "com.wkwt.app.features.items.moments.AntiMomentCommentsDelete",
    "com.wkwt.app.features.items.moments.AntiMomentsDelete",
    "com.wkwt.app.features.items.moments.AutoRefresh",
    "com.wkwt.app.features.items.moments.CustomDetails",
    "com.wkwt.app.features.items.moments.CustomSourceApp",
    "com.wkwt.app.features.items.moments.DisableMomentsFolding",
    "com.wkwt.app.features.items.moments.DisableVideosAutoPlay",
    "com.wkwt.app.features.items.moments.DisplayDetails",
    "com.wkwt.app.features.items.moments.EnhanceQuery",
    "com.wkwt.app.features.items.moments.FakeMomentsLikes",
    "com.wkwt.app.features.items.moments.ForwardMessagesToMoments",
    "com.wkwt.app.features.items.moments.MomentsEditorBackOptimization",
    "com.wkwt.app.features.items.moments.NoCloseVideoPlayerOnClick",
    "com.wkwt.app.features.items.moments.NoCompressUploadedImages",
    "com.wkwt.app.features.items.moments.OpenDetailsOnItemClick",
    "com.wkwt.app.features.items.moments.RemoveMomentsAds",
    "com.wkwt.app.features.items.moments.RepostMoments",
    "com.wkwt.app.features.items.profile.RemoveSignatureLimits",
    "com.wkwt.app.features.items.profile.RemoveTextStatusLengthLimit",
    "com.wkwt.app.features.items.profile.SetProfileNickname",
    "com.wkwt.app.features.items.profile.UploadTransparentAvatars",
    "com.wkwt.app.features.items.system.CustomDpi",
    "com.wkwt.app.features.items.system.QrCodeRecord",
    "com.wkwt.app.features.items.system.RemoveQrCodeScanLimit",
)


class FeaturesKspProvider : SymbolProcessorProvider {
    override fun create(environment: SymbolProcessorEnvironment): SymbolProcessor =
        FeaturesScanner(environment.codeGenerator, environment.logger)
}

/**
 * Generates runtime registries for source Feature and ExtensionPack objects.
 *
 * Multiple Feature objects may share one source file. They are registered independently while
 * [FeaturesProvider.SOURCE_KEY_BY_FEATURE] maps each object back to the same source key, so the
 * file-based new-feature timestamp remains shared without imposing a one-object-per-file layout.
 */
class FeaturesScanner(
    private val codeGenerator: CodeGenerator,
    private val logger: KSPLogger,
) : SymbolProcessor {
    private var generated = false

    @OptIn(KspExperimental::class)
    override fun process(resolver: Resolver): List<KSAnnotated> {
        if (generated) return emptyList()
        generated = true

        val objects = resolver.getAllFiles()
            .flatMap { file -> file.declarations.flatMap(KSDeclaration::classDeclarationsRecursively) }
            .filter { it.classKind == ClassKind.OBJECT }
            .toList()
        val allFeatures = objects
            .filter { it.isSubtypeOf(BASE_FEATURE) }
            .sortedBy { it.qualifiedName!!.asString() }
        val features = pruneToWhitelist(allFeatures)
        val extensionPacks = objects
            .filter { it.isSubtypeOf(EXTENSION_PACK) }
            .sortedBy { it.qualifiedName!!.asString() }

        if (allFeatures.isEmpty()) {
            logger.error("No BaseFeature objects were discovered in app sources")
            return emptyList()
        }
        if (extensionPacks.isEmpty()) {
            logger.error("No ExtensionPack objects were discovered in app sources")
            return emptyList()
        }

        generateFeaturesProvider(features)
        generateDexResolutionRegistry(features.filter { feature ->
            feature.getAllProperties().any {
                it.type.resolve().declaration.qualifiedName?.asString() in DEX_DELEGATE_TYPES
            }
        })
        generateFeatureDependencies(features)
        generateExtensionPacksProvider(extensionPacks)
        return emptyList()
    }

    /**
     * Keeps the whitelist plus everything those features transitively reference, so retained
     * features never touch a class R8 would otherwise strip. Dropped features stay in source
     * (cross references keep compiling) but leave [FeaturesProvider], letting R8 remove them.
     */
    private fun pruneToWhitelist(all: List<KSClassDeclaration>): List<KSClassDeclaration> {
        if (all.isEmpty()) return all
        val symbols = all.associateWith { symbol ->
            FeatureReferenceScanner.FeatureSymbol(
                qualifiedName = symbol.qualifiedName!!.asString(),
                simpleName = symbol.simpleName.asString(),
                packageName = symbol.packageName.asString(),
            )
        }
        val byQualifiedName = all.associateBy { it.qualifiedName!!.asString() }
        val direct = sortedMapOf<String, Set<String>>()
        all.groupBy { it.containingFile!! }.forEach { (file, fileFeatures) ->
            direct += FeatureReferenceScanner.scan(
                source = java.io.File(file.filePath).readText(),
                packageName = file.packageName.asString(),
                fileFeatures = fileFeatures.map(symbols::getValue),
                features = symbols.values.toList(),
            )
        }
        val closure = mutableSetOf<String>()
        val pending = ArrayDeque<String>()
        WKWT_KEPT_QUALIFIED_NAMES.filter { it in byQualifiedName }.forEach { pending.addLast(it) }
        while (pending.isNotEmpty()) {
            val current = pending.removeLast()
            if (!closure.add(current)) continue
            direct[current].orEmpty().forEach { dep ->
                if (dep in byQualifiedName && dep !in closure) pending.addLast(dep)
            }
        }
        return all.filter { it.qualifiedName!!.asString() in closure }
    }

    private fun generateFeaturesProvider(symbols: List<KSClassDeclaration>) {
        val baseFeature = ClassName(FEATURES_CORE_PACKAGE, "BaseFeature")
        val listType = ClassName("kotlin.collections", "List").parameterizedBy(baseFeature)
        val sourceMapType = ClassName("kotlin.collections", "Map").parameterizedBy(
            baseFeature,
            ClassName("kotlin", "String"),
        )
        val featureList = CodeBlock.builder().apply {
            add("validateFeatures(\n")
            indent()
            add("listOf(\n")
            indent()
            symbols.forEach { add("%T,\n", it.toClassName()) }
            unindent()
            add(")\n")
            unindent()
            add(").sortedWith(\n")
            indent()
            add("compareBy(\n")
            indent()
            add("{ feature ->\n")
            indent()
            add("when (feature) {\n")
            indent()
            add("is %T -> 1\n", ClassName(FEATURES_CORE_PACKAGE, "ClickableFeature"))
            add("is %T -> 0\n", ClassName(FEATURES_CORE_PACKAGE, "SwitchFeature"))
            add("else -> 2\n")
            unindent()
            add("}\n")
            unindent()
            add("},\n")
            add("{ feature -> feature.technicalId },\n")
            unindent()
            add(")\n")
            unindent()
            add(")")
        }.build()
        val sourceKeys = CodeBlock.builder().apply {
            add("mapOf(\n")
            indent()
            symbols.forEach { symbol ->
                val source = symbol.containingFile!!
                val sourceKey = source.packageName.asString().replace('.', '/') + "/" + source.fileName
                add("%T to %S,\n", symbol.toClassName(), sourceKey)
            }
            unindent()
            add(")")
        }.build()
        val provider = TypeSpec.objectBuilder("FeaturesProvider")
            .addProperty(PropertySpec.builder("ALL_FEATURES", listType).initializer(featureList).build())
            .addProperty(
                PropertySpec.builder("SOURCE_KEY_BY_FEATURE", sourceMapType)
                    .initializer(sourceKeys)
                    .build(),
            )
            .addKdoc("Auto-generated runtime Feature registry. Do not edit manually.\n")
            .build()
        FileSpec.builder(FEATURES_CORE_PACKAGE, "FeaturesProvider")
            .addType(provider)
            .build()
            .writeTo(codeGenerator, dependencies(symbols))
    }

    private fun generateDexResolutionRegistry(symbols: List<KSClassDeclaration>) {
        val entryType = ClassName(FEATURES_CORE_PACKAGE, "DexResolutionTestEntry")
        val stringType = ClassName("kotlin", "String")
        val entryClass = TypeSpec.classBuilder(entryType.simpleName)
            .addModifiers(com.squareup.kotlinpoet.KModifier.DATA)
            .primaryConstructor(FunSpec.constructorBuilder().addParameter("className", stringType).build())
            .addProperty(PropertySpec.builder("className", stringType).initializer("className").build())
            .build()
        val entries = CodeBlock.builder().apply {
            add("listOf(\n")
            indent()
            symbols.forEach { add("%T(%S),\n", entryType, it.qualifiedName!!.asString()) }
            unindent()
            add(")")
        }.build()
        val registry = TypeSpec.objectBuilder("DexResolutionTestRegistry")
            .addProperty(
                PropertySpec.builder(
                    "ITEMS",
                    ClassName("kotlin.collections", "List").parameterizedBy(entryType),
                ).initializer(entries).build(),
            )
            .addKdoc("Auto-generated lazy registry for desktop Dex tests.\n")
            .build()
        FileSpec.builder(FEATURES_CORE_PACKAGE, "DexResolutionTestRegistry")
            .addType(entryClass)
            .addType(registry)
            .build()
            .writeTo(codeGenerator, dependencies(symbols))
    }

    /**
     * Direct Feature → Feature references found in each feature's source (see
     * [FeatureReferenceScanner]); the app derives transitive dependencies at runtime.
     */
    private fun generateFeatureDependencies(symbols: List<KSClassDeclaration>) {
        val featureSymbols = symbols.associateWith { symbol ->
            FeatureReferenceScanner.FeatureSymbol(
                qualifiedName = symbol.qualifiedName!!.asString(),
                simpleName = symbol.simpleName.asString(),
                packageName = symbol.packageName.asString(),
            )
        }
        val byQualifiedName = symbols.associateBy { it.qualifiedName!!.asString() }
        val direct = sortedMapOf<String, Set<String>>()
        symbols.groupBy { it.containingFile!! }.forEach { (file, fileSymbols) ->
            direct += FeatureReferenceScanner.scan(
                source = java.io.File(file.filePath).readText(),
                packageName = file.packageName.asString(),
                fileFeatures = fileSymbols.map(featureSymbols::getValue),
                features = featureSymbols.values.toList(),
            )
        }

        val baseFeature = ClassName(FEATURES_CORE_PACKAGE, "BaseFeature")
        val mapType = ClassName("kotlin.collections", "Map").parameterizedBy(
            baseFeature,
            ClassName("kotlin.collections", "List").parameterizedBy(baseFeature),
        )
        val initializer = CodeBlock.builder().apply {
            add("mapOf(\n")
            indent()
            direct.filterValues { it.isNotEmpty() }.forEach { (feature, dependencies) ->
                add("%T to listOf(", byQualifiedName.getValue(feature).toClassName())
                dependencies.sorted().forEachIndexed { index, dependency ->
                    if (index > 0) add(", ")
                    add("%T", byQualifiedName.getValue(dependency).toClassName())
                }
                add("),\n")
            }
            unindent()
            add(")")
        }.build()
        val registry = TypeSpec.objectBuilder("GeneratedFeatureDependencies")
            .addProperty(PropertySpec.builder("DIRECT", mapType).initializer(initializer).build())
            .addKdoc("Auto-generated direct Feature dependencies scanned from source. Do not edit manually.\n")
            .build()
        FileSpec.builder(FEATURES_CORE_PACKAGE, "GeneratedFeatureDependencies")
            .addType(registry)
            .build()
            .writeTo(codeGenerator, dependencies(symbols))
    }

    private fun generateExtensionPacksProvider(symbols: List<KSClassDeclaration>) {
        val extensionPack = ClassName(EXTENSIONS_PACKAGE, "ExtensionPack")
        val initializer = CodeBlock.builder().apply {
            add("validateExtensionPacks(\n")
            indent()
            add("listOf(\n")
            indent()
            symbols.forEach { add("%T,\n", it.toClassName()) }
            unindent()
            add(").sortedWith(compareBy({ it.displayOrder }, { it.id })),\n")
            unindent()
            add(")")
        }.build()
        val provider = TypeSpec.objectBuilder("ExtensionPacksProvider")
            .addProperty(
                PropertySpec.builder(
                    "ALL_PACKS",
                    ClassName("kotlin.collections", "List").parameterizedBy(extensionPack),
                ).initializer(initializer).build(),
            )
            .addKdoc("Auto-generated extension pack registry. Do not edit manually.\n")
            .build()
        FileSpec.builder(EXTENSIONS_PACKAGE, "ExtensionPacksProvider")
            .addType(provider)
            .build()
            .writeTo(codeGenerator, dependencies(symbols))
    }

    private fun dependencies(symbols: List<KSClassDeclaration>): Dependencies = Dependencies(
        aggregating = true,
        *symbols.map { it.containingFile!! }.distinct().toTypedArray(),
    )
}

@OptIn(KspExperimental::class)
private fun KSClassDeclaration.isSubtypeOf(qualifiedName: String): Boolean =
    getAllSuperTypes().any { it.declaration.qualifiedName?.asString() == qualifiedName }

private fun KSDeclaration.classDeclarationsRecursively(): Sequence<KSClassDeclaration> = sequence {
    val declaration = this@classDeclarationsRecursively
    if (declaration is KSClassDeclaration) {
        yield(declaration)
        declaration.declarations.forEach { child ->
            yieldAll(child.classDeclarationsRecursively())
        }
    }
}
