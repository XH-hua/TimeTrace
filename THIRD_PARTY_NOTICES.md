# 第三方组件与数据许可 / Third-party notices

TimeTrace 原创代码采用 **GPL-3.0-only**；本声明不变更第三方代码、工具或数据的原有许可。当前公开整理版本仅在项目所有者可授权范围内授予 GPLv3 权利。

| 组件 | 版本/用途 | 许可及来源 |
|---|---|---|
| AndroidX、Jetpack Compose、Material3、Room、DataStore、WorkManager、AndroidX Test | `gradle/libs.versions.toml` 固定版本，应用/测试依赖 | Apache-2.0，https://developer.android.com/jetpack/androidx |
| Kotlin、KSP、kotlinx.coroutines | Kotlin 2.2.10、KSP 2.2.10-2.0.2、Coroutines 1.10.2 | Apache-2.0，https://github.com/JetBrains/kotlin 、https://github.com/google/ksp 、https://github.com/Kotlin/kotlinx.coroutines |
| Android Gradle Plugin、Gradle wrapper | 9.2.1 / 9.4.1，构建工具；wrapper JAR/脚本包含原版权 | Apache-2.0，https://github.com/gradle/gradle ；[wrapper 许可](licenses/Apache-2.0-Gradle-wrapper.txt) |
| OkHttp、MockWebServer | 4.12.0，WebDAV/测试依赖 | Apache-2.0，https://square.github.io/okhttp/ |
| Kyant0 AndroidLiquidGlass/backdrop | 1.0.6；项目使用 API，自定义玻璃效果参考上游示例，原效果有修改 | Apache-2.0，Copyright 2025 Kyant；https://github.com/Kyant0/AndroidLiquidGlass/tree/1.0.6 ，[许可](licenses/Apache-2.0-Kyant.txt) |
| Google Material Icons | Compose 图标及三个本地矢量钟表、计时及勾选图标（外形和路径符合 Material Icons） | Apache-2.0，Google Material Design Icons；https://github.com/google/material-design-icons ，[许可](licenses/Apache-2.0-Material-icons.txt) |
| JUnit 4 | 4.13.2，仅测试依赖，不随 APK 运行时分发 | EPL-1.0，https://github.com/junit-team/junit4/tree/r4.13.2 ，[许可](licenses/EPL-1.0-JUnit4.txt) |
| pypinyin | 0.55.0，仅生成工具；重跑生成过程逐字匹配现存 6763 字的 `PinyinTable.kt` | MIT，mozillazg；https://github.com/mozillazg/python-pinyin/tree/v0.55.0 ，[许可](licenses/MIT-pypinyin.txt) |
| pinyin-data | v0.15.0，单字字典原始数据；经 pypinyin 去声调、裁剪和重新编码；生成表保留其原始数据许可 | MIT，Copyright (c) 2016 mozillazg；https://github.com/mozillazg/pinyin-data/tree/v0.15.0 ，[许可](licenses/MIT-pinyin-data.txt) |
| Unicode Unihan | Unicode 16.0.0，pinyin-data v0.15.0 数据来源之一 | Unicode License；© 2024 Unicode, Inc.；[版本说明](licenses/Unicode-16.0.0-ReadMe.txt)、[Unicode 许可](licenses/Unicode-3.0.txt)，https://www.unicode.org/versions/Unicode16.0.0/ |

数据核对：pypinyin v0.55.0 的 Makefile 从 pinyin-data/pinyin.txt 构建单字数据；pinyin-data v0.15.0 的 merge_unihan.py 列出了合并输入，没有加载单独的 cc_cedict.txt/zdic.txt 文件。TimeTrace 没有打包整套 Python 库或完整词组字典。Unicode 和 MIT 许可、作者及数据来源独立保留。

依赖的传递组件仍按各自许可分发；这份清单覆盖直接依赖及源码中已辨认的素材，并不是未来 APK 全量传递依赖 SBOM。实际发布 APK 前另行检查解析依赖与随包许可文本，补全额外 NOTICE。原始第三方版权不得移除。
