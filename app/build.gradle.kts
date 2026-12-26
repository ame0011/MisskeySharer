import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    // Aboutページで表示する依存ライブラリとライセンス情報をビルド時に収集する
    alias(libs.plugins.aboutlibraries)
}

// リリース署名の設定。
// リポジトリ直下の keystore.properties（.gitignore 済み）が存在する場合のみ署名を行う。
// ファイルが無い場合は未署名の Release APK が出力される。
val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.exists()) {
        keystorePropertiesFile.inputStream().use { load(it) }
        listOf("storeFile", "storePassword", "keyAlias", "keyPassword").forEach { key ->
            requireNotNull(getProperty(key)) {
                "keystore.properties の '$key' が未設定です。keystore.properties.example を参照してください。"
            }
        }
    }
}

android {
    namespace = "com.amesingularity.misskeysharer"
    compileSdk = 37
    compileSdkMinor = 1

    defaultConfig {
        applicationId = "com.amesingularity.misskeysharer"
        minSdk = 26
        targetSdk = 37
        versionCode = 3
        versionName = "0.3.0"
    }

    signingConfigs {
        create("release") {
            if (keystorePropertiesFile.exists()) {
                storeFile = rootProject.file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            if (keystorePropertiesFile.exists()) {
                signingConfig = signingConfigs.getByName("release")
            } else {
                logger.warn("keystore.properties が見つからないため、リリース APK は未署名になります。")
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }
}

// Robolectric はネイティブライブラリを System::load でロードする。
// JDK 24 以降（JEP 481）では restricted method とみなされ警告になるため、
// 単体テストの JVM に native access を明示的に有効化する。
tasks.withType<Test>().configureEach {
    jvmArgs = jvmArgs + listOf("--enable-native-access=ALL-UNNAMED")
}

// Compose Preview は各ビルドバリアントでユニットテストが有効であることを要求する
// （リソース APK に Android XML リソースやテーマをパッケージするため）。
// AGP 9.x では release バリアントのユニットテストが既定で無効のため、明示的に有効化する。
androidComponents {
    beforeVariants(selector().withBuildType("release")) { variantBuilder ->
        (variantBuilder as com.android.build.api.variant.HasUnitTestBuilder).enableUnitTest = true
    }
}

dependencies {
    // Jetpack Compose (BOMでバージョン管理)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    // アニメーション (AnimatedContent / AnimatedVisibility 等)。画面遷移・状態変化モーションで使用
    implementation(libs.compose.animation)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    // Material Symbols (Rounded スタイルの vector 群)。非推奨となった material-icons-core の代替。
    implementation(libs.symbols.material.vectors.rounded)
    debugImplementation(libs.compose.ui.tooling)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.coroutines.android)

    // Misskey API (HTTP) 通信用
    implementation(libs.okhttp)

    // 画像読み込み（アカウントアバター等）。ネットワーク読み込みにcoil-network-okhttpが必要。
    // OkHttpは競合解決でプロジェクトの5.5.1に統一される（CoilはOkHttp 5とバイナリ互換）。
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)

    // Aboutページでのライセンス一覧表示
    implementation(libs.aboutlibraries.compose.m3)

    // 単体テスト
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.mockwebserver3)
}
