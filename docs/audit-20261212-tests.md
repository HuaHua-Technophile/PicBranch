## K80 Pro 实机与 JVM 逐项核验

当前调试包元数据为 2.22.1（58） `dev.picbranch.audit`。设备记录分为前期旧构建（P）、中间候选（C）及 `final-` 前缀的最终轮（F）。日志仅标识执行批次，无法单独证明每次安装的 APK 校验值。

按当前源码中 `@Test` 标注的方法列计划。每轮按类名和方法名去重，实际执行数为通过加失败。跳过、启动后未完成和未执行分别计算。重复次数为首次以外的启动记录，包括中断。

实机结果按同批次、同序号、同类和方法的启动码 1 与结束码配对。0 为通过，−1 或 −2 为失败，−3 或 −4 为跳过。进程退出与单例结论分别记录。中断前已完成的用例保留，重跑按最后一个完整结果计，后续又中断时单列。旧构建和中间候选的结果不计入最终轮。

| 范围 | 计划 | 实际执行 | 通过 | 失败 | 跳过 | 未完成 | 未执行 | 重复次数 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 前期旧构建 | 274 | 83 | 83 | 0 | 0 | 0 | 191 | 0 |
| 中间候选 | 274 | 170 | 167 | 3 | 0 | 1 | 103 | 41 |
| 最终轮 | 274 | 169 | 167 | 2 | 0 | 1 | 104 | 92 |
| 实机各轮合并 | 274 | 219 | 217 | 2 | 0 | 1 | 54 | 337 |
| JVM 最新 XML | 52 | 52 | 52 | 0 | 0 | 0 | 0 | 0 |

有 50 项仅在前期或中间候选取得完整结果，54 项各轮均未见启动记录。未执行表示缺少可配对的实机证据，具体原因须结合测试条件核对。

### 实机批次与中断

下表按原始日志最后写入时间排序。声明数来自 `numtests`。未启动为声明数减去已启动数，重跑之间可能重叠。

| 批次 | 写入时间 | 原始日志 | 声明 | 启动 | 通过 | 失败 | 跳过 | 中断 | 未启动 | 进程 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| P01 | 12-12 11:21:45 | `pre1-decode-5c1e3726b2d447f787e88e20ee7579e1.log` | 9 | 9 | 9 | 0 | 0 | 0 | 0 | 正常结束 |
| P02 | 12-12 11:21:47 | `pre1-suite-555e807151fb4ec99be83deec9395af9.log` | 59 | 59 | 59 | 0 | 0 | 0 | 0 | 正常结束 |
| P03 | 12-12 11:24:34 | `preui-selection-421257e1eb8a4366b3a6aad4494cd689.log` | 3 | 3 | 3 | 0 | 0 | 0 | 0 | 正常结束 |
| P04 | 12-12 11:25:06 | `preui-access-29a3a36f7efa4f479ff94964c47c7ebc.log` | 1 | 1 | 1 | 0 | 0 | 0 | 0 | 正常结束 |
| P05 | 12-12 11:25:09 | `preui-settings-86728d4200c2412699397295061c8398.log` | 4 | 4 | 4 | 0 | 0 | 0 | 0 | 正常结束 |
| P06 | 12-12 11:25:13 | `preui-benchmark-5e197f3a76a24c5f86c24183dcff47ad.log` | 1 | 1 | 1 | 0 | 0 | 0 | 0 | 正常结束 |
| P07 | 12-12 11:25:27 | `preui-reader-934a74f1ab8a4c3ca4e9a7260c5b166b.log` | 6 | 6 | 6 | 0 | 0 | 0 | 0 | 正常结束 |
| C01 | 12-12 11:26:36 | `display-112635500814.log` | 39 | 39 | 39 | 0 | 0 | 0 | 0 | 正常结束 |
| C02 | 12-12 11:27:10 | `read-112637053843.log` | 21 | 21 | 19 | 1 | 0 | 1 | 0 | 未见结束码 |
| C03 | 12-12 11:35:06 | `bar-113328481765.log` | 7 | 1 | 0 | 0 | 0 | 1 | 6 | 进程崩溃 |
| C04 | 12-12 11:35:58 | `bar-113533468560.log` | 7 | 7 | 5 | 2 | 0 | 0 | 0 | 正常结束 |
| C05 | 12-12 11:36:31 | `setA-113559227552.log` | 35 | 35 | 34 | 1 | 0 | 0 | 0 | 正常结束 |
| C06 | 12-12 11:37:57 | `bar-113706389041.log` | 11 | 11 | 10 | 1 | 0 | 0 | 0 | 正常结束 |
| C07 | 12-12 11:37:59 | `index-113757759094.log` | 45 | 45 | 45 | 0 | 0 | 0 | 0 | 正常结束 |
| C08 | 12-12 11:44:55 | `anchor-114406289812.log` | 19 | 19 | 18 | 1 | 0 | 0 | 0 | 正常结束 |
| C09 | 12-12 11:46:54 | `explore1-114503348778.log` | 27 | 22 | 18 | 3 | 0 | 1 | 5 | 进程崩溃 |
| C10 | 12-12 11:48:26 | `key-114732422077.log` | 16 | 12 | 11 | 0 | 0 | 1 | 4 | 进程崩溃 |
| F01 | 12-12 12:00:38 | `final-home-120018272732.log` | 4 | 4 | 4 | 0 | 0 | 0 | 0 | 正常结束 |
| F02 | 12-12 12:00:40 | `final-db-120039112510.log` | 53 | 53 | 53 | 0 | 0 | 0 | 0 | 正常结束 |
| F03 | 12-12 12:00:44 | `final-image-120040642547.log` | 16 | 16 | 16 | 0 | 0 | 0 | 0 | 正常结束 |
| F04 | 12-12 12:00:51 | `final-spacing-120045290962.log` | 5 | 1 | 0 | 0 | 0 | 1 | 4 | 进程崩溃 |
| F05 | 12-12 12:02:42 | `final-spacing-120145991938.log` | 5 | 1 | 0 | 0 | 0 | 1 | 4 | 进程崩溃 |
| F06 | 12-12 12:03:38 | `final-read-120242668758.log` | 11 | 2 | 1 | 0 | 0 | 1 | 9 | 进程崩溃 |
| F07 | 12-12 12:03:41 | `final-search-120339245457.log` | 6 | 1 | 0 | 0 | 0 | 1 | 5 | 进程崩溃 |
| F08 | 12-12 12:10:39 | `final-home-121036136974.log` | 4 | 4 | 3 | 1 | 0 | 0 | 0 | 正常结束 |
| F09 | 12-12 12:10:42 | `final-db-121040642967.log` | 53 | 53 | 53 | 0 | 0 | 0 | 0 | 正常结束 |
| F10 | 12-12 12:11:41 | `final-image-121042312814.log` | 16 | 16 | 15 | 0 | 0 | 1 | 0 | 进程崩溃 |
| F11 | 12-12 12:11:57 | `final-spacing-121142666318.log` | 5 | 5 | 5 | 0 | 0 | 0 | 0 | 正常结束 |
| F12 | 12-12 12:12:09 | `final-read-121157438518.log` | 11 | 11 | 11 | 0 | 0 | 0 | 0 | 正常结束 |
| F13 | 12-12 12:12:20 | `final-search-121210066541.log` | 6 | 6 | 5 | 1 | 0 | 0 | 0 | 正常结束 |
| F14 | 12-12 12:13:30 | `final-browse-121221090656.log` | 10 | 9 | 7 | 1 | 0 | 1 | 1 | 进程崩溃 |
| F15 | 12-12 12:13:32 | `final-head-121331117697.log` | 49 | 49 | 49 | 0 | 0 | 0 | 0 | 正常结束 |
| F16 | 12-12 12:13:42 | `final-startup-121333567152.log` | 10 | 10 | 10 | 0 | 0 | 0 | 0 | 正常结束 |
| F17 | 12-12 12:14:46 | `final-preferences-121343384658.log` | 12 | 7 | 5 | 1 | 0 | 1 | 5 | 进程崩溃 |
| F18 | 12-12 12:14:50 | `final-view-121447361052.log` | 15 | 2 | 1 | 0 | 0 | 1 | 13 | 进程崩溃 |
| F19 | 12-12 12:15:44 | `final-selection-121506927487.log` | 3 | 3 | 2 | 1 | 0 | 0 | 0 | 正常结束 |
| F20 | 12-12 12:15:48 | `final-width-121544662032.log` | 2 | 2 | 2 | 0 | 0 | 0 | 0 | 正常结束 |
| F21 | 12-12 12:16:12 | `final-cache-121549144306.log` | 1 | 1 | 0 | 1 | 0 | 0 | 0 | 正常结束 |
| F22 | 12-12 12:19:29 | `final-home-isolated-121928437064.log` | 1 | 1 | 1 | 0 | 0 | 0 | 0 | 正常结束 |
| F23 | 12-12 12:19:31 | `final-cache-isolated-121930028819.log` | 1 | 1 | 1 | 0 | 0 | 0 | 0 | 正常结束 |
| F24 | 12-12 12:20:10 | `final-font-122008805350.log` | 1 | 1 | 0 | 1 | 0 | 0 | 0 | 正常结束 |
| F25 | 12-12 12:20:13 | `final-browse-scope-122011158627.log` | 1 | 1 | 0 | 1 | 0 | 0 | 0 | 正常结束 |
| F26 | 12-12 12:20:16 | `final-reader-scroll-122014221826.log` | 1 | 1 | 1 | 0 | 0 | 0 | 0 | 正常结束 |
| F27 | 12-12 12:21:12 | `final-field-drag-122016543209.log` | 1 | 1 | 0 | 0 | 0 | 1 | 0 | 进程崩溃 |

另有 10 条仅含输出或性能数据的状态通报，缺少类名和方法名，未计为测试通过。

### 失败、中断与跳过的后续处理

| 方法 | 异常记录 | 后续处理 | 最终轮 |
| --- | --- | --- | --- |
| [`AppearanceNavigationDeviceTest#floatingAlbumToolbarsKeepEqualModeWidthsAcrossSpacingModes`](../app/src/androidTest/java/dev/picbranch/AppearanceNavigationDeviceTest.java#L783) | C03.1 未完成（进程崩溃）、C04.1 失败（Activity 已销毁）、C10.12 未完成（进程崩溃）、F04.1 未完成（进程崩溃）、F05.1 未完成（进程崩溃） | 最终轮复测通过 F11.1 | 通过 F11.1（3 次） |
| [`BrowseSelectionDeviceTest#homeSelectionClearsOnTabChangeAndTapsOpenAlbumsAgain`](../app/src/androidTest/java/dev/picbranch/BrowseSelectionDeviceTest.java#L101) | F08.4 失败（NullPointerException）、F19.3 失败（断言失败） | 最终轮复测通过 F22.1 | 通过 F22.1（4 次） |
| [`ExplorerNavigationTest#compactExplorerToolbarKeepsSearchAndScanCancelReachable`](../app/src/androidTest/java/dev/picbranch/ExplorerNavigationTest.java#L953) | C04.3 失败（断言失败） | 最终轮复测通过 F14.2 | 通过 F14.2（2 次） |
| [`ExplorerNavigationTest#directoryShowsFilesWhileVideoTraversalAndMetadataAreOptional`](../app/src/androidTest/java/dev/picbranch/ExplorerNavigationTest.java#L360) | C09.19 失败（未找到所在目录的排序菜单）、F14.9 未完成（进程崩溃）、F25.1 失败（断言失败） | 失败待复测 | 失败 F25.1（2 次） |
| [`ExplorerNavigationTest#folderAndViewerBackPreserveLocationAndDeepPagesSurviveLayoutSwitch`](../app/src/androidTest/java/dev/picbranch/ExplorerNavigationTest.java#L101) | C09.16 失败（断言失败） | 最终轮复测通过 F14.6 | 通过 F14.6 |
| [`ExplorerNavigationTest#searchKeepsCurrentScopeAndViewerOrder`](../app/src/androidTest/java/dev/picbranch/ExplorerNavigationTest.java#L1276) | C09.11 失败（旋转后查询或位置未恢复）、F14.1 失败（断言失败） | 最终轮复测通过 F20.2 | 通过 F20.2（2 次） |
| [`HomeDisplayOptionsTest#draggingAFieldChangesTheSavedCoverOrder`](../app/src/androidTest/java/dev/picbranch/HomeDisplayOptionsTest.java#L334) | F17.7 未完成（进程崩溃）、F27.1 未完成（进程崩溃） | 最近一次中断，待完整复测 | 未完成 F27.1（2 次） |
| [`HomeDisplayOptionsTest#homeAndExplorerShareFiveTextPresetsWithIndependentValues`](../app/src/androidTest/java/dev/picbranch/HomeDisplayOptionsTest.java#L240) | F17.5 失败（断言失败）、F24.1 失败（NullPointerException） | 失败待复测 | 失败 F24.1（2 次） |
| [`HomeSearchDeviceTest#revokedTreeHidesWarmCoverAndHistoryUntilTheGrantReturns`](../app/src/androidTest/java/dev/picbranch/HomeSearchDeviceTest.java#L231) | F07.1 未完成（进程崩溃） | 最终轮复测通过 F13.1 | 通过 F13.1（4 次） |
| [`HomeSearchDeviceTest#settingSearchRestoresInputAndMatchesSynonymsAndSectionsFromBothEntries`](../app/src/androidTest/java/dev/picbranch/HomeSearchDeviceTest.java#L123) | C09.22 未完成（进程崩溃） | 最终轮复测通过 F13.2 | 通过 F13.2 |
| [`HomeSearchDeviceTest#sixToolbarActionsFitA320DpHeader`](../app/src/androidTest/java/dev/picbranch/HomeSearchDeviceTest.java#L316) | F13.3 失败（断言失败） | 最终轮复测通过 F20.1 | 通过 F20.1（2 次） |
| [`SettingsSearchDeviceTest#readerSearchOpensTheActualControlAndShowsAnEmptyResult`](../app/src/androidTest/java/dev/picbranch/SettingsSearchDeviceTest.java#L84) | C05.24 失败（断言失败） | 中间候选复测通过 C06.8 | 未执行 |
| [`ui.PreviewVersionTest#offlineUnversionedPreviewSurvivesNewGenerationAndNewBytesReplaceIt`](../app/src/androidTest/java/dev/picbranch/ui/PreviewVersionTest.java#L30) | F10.16 未完成（进程崩溃）、F21.1 失败（断言失败） | 最终轮复测通过 F23.1 | 通过 F23.1（4 次） |
| [`ui.ReaderNavigationTest#continuousAxesCanRestBetweenImagesAndKeepTheBookmark`](../app/src/androidTest/java/dev/picbranch/ui/ReaderNavigationTest.java#L309) | F18.2 未完成（进程崩溃） | 最终轮复测通过 F26.1 | 通过 F26.1（2 次） |
| [`ui.ReadingToolsTest#directOpenTapsStripSeekAndList`](../app/src/androidTest/java/dev/picbranch/ui/ReadingToolsTest.java#L140) | C02.9 失败（布局切换后的阅读位置不符）、C06.10 失败（布局切换后的阅读位置不符）、C08.2 失败（布局切换后的阅读位置不符）、F06.2 未完成（进程崩溃） | 最终轮复测通过 F12.2 | 通过 F12.2（2 次） |
| [`ui.ViewerOverlayTest#globalTextEffectUpdatesOpenViewerWithoutMovingItsPhoto`](../app/src/androidTest/java/dev/picbranch/ui/ViewerOverlayTest.java#L280) | C02.21 未完成（未见结束码） | 中间候选复测通过 C08.16 | 未执行 |

### 实机用例明细

批次后的数字为日志中 `current` 序号。下表中旧构建、中间候选、最终轮各自独立取最后完整结果。

#### AlbumEntryDeviceTest（1）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`AlbumEntryDeviceTest#shelfAndExplorerKeepTheSearchAndUpperGlassInPlace`](../app/src/androidTest/java/dev/picbranch/AlbumEntryDeviceTest.java#L28) | 未执行 | 通过 C10.8（3 次） | 通过 F11.5 |

#### AppLanguageDeviceTest（4）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`AppLanguageDeviceTest#allSevenLanguagesResolveChromeAndSafeErrors`](../app/src/androidTest/java/dev/picbranch/AppLanguageDeviceTest.java#L22) | 未执行 | 未执行 | 未执行 |
| [`AppLanguageDeviceTest#languageControlsApplyAndCanReturnToSystem`](../app/src/androidTest/java/dev/picbranch/AppLanguageDeviceTest.java#L55) | 未执行 | 未执行 | 未执行 |
| [`AppLanguageDeviceTest#languageOptionsAreAtTheBottomAndSearchableByAnOption`](../app/src/androidTest/java/dev/picbranch/AppLanguageDeviceTest.java#L75) | 未执行 | 未执行 | 未执行 |
| [`AppLanguageDeviceTest#chineseLanguageChoicesUseFourColumnsAtPhoneWidth`](../app/src/androidTest/java/dev/picbranch/AppLanguageDeviceTest.java#L130) | 未执行 | 未执行 | 未执行 |

#### AppearanceNavigationDeviceTest（13）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`AppearanceNavigationDeviceTest#applicationDialogsShareWindowMotionBeforeShowing`](../app/src/androidTest/java/dev/picbranch/AppearanceNavigationDeviceTest.java#L44) | 未执行 | 未执行 | 未执行 |
| [`AppearanceNavigationDeviceTest#themeAndAccentApplyToNativeWidgetsAndSurviveRecreation`](../app/src/androidTest/java/dev/picbranch/AppearanceNavigationDeviceTest.java#L68) | 未执行 | 未执行 | 未执行 |
| [`AppearanceNavigationDeviceTest#dockFollowsScrollAndSwitchesSourceTabs`](../app/src/androidTest/java/dev/picbranch/AppearanceNavigationDeviceTest.java#L135) | 未执行 | 未执行 | 未执行 |
| [`AppearanceNavigationDeviceTest#dockLabelsUpdateImmediatelyFromSettingsAndSettingsSearch`](../app/src/androidTest/java/dev/picbranch/AppearanceNavigationDeviceTest.java#L246) | 未执行 | 未执行 | 未执行 |
| [`AppearanceNavigationDeviceTest#readerSettingsEntrySharesTheDockLabelChoiceAfterRecreation`](../app/src/androidTest/java/dev/picbranch/AppearanceNavigationDeviceTest.java#L319) | 未执行 | 未执行 | 未执行 |
| [`AppearanceNavigationDeviceTest#sharedToolbarActionsSlideAndRecoverOnRapidTabChanges`](../app/src/androidTest/java/dev/picbranch/AppearanceNavigationDeviceTest.java#L428) | 未执行 | 未执行 | 未执行 |
| [`AppearanceNavigationDeviceTest#fittedToolbarStartsAtTheCurrentlyDrawnIconCenters`](../app/src/androidTest/java/dev/picbranch/AppearanceNavigationDeviceTest.java#L502) | 未执行 | 未执行 | 未执行 |
| [`AppearanceNavigationDeviceTest#homeTraversalDefaultsAndKeepsBothTabsIndependent`](../app/src/androidTest/java/dev/picbranch/AppearanceNavigationDeviceTest.java#L604) | 未执行 | 未执行 | 未执行 |
| [`AppearanceNavigationDeviceTest#narrowHomeToolbarKeepsTheViewPairAndSearchReachable`](../app/src/androidTest/java/dev/picbranch/AppearanceNavigationDeviceTest.java#L643) | 未执行 | 通过 C06.2（2 次） | 通过 F11.3 |
| [`AppearanceNavigationDeviceTest#floatingAlbumToolbarsKeepEqualModeWidthsAcrossSpacingModes`](../app/src/androidTest/java/dev/picbranch/AppearanceNavigationDeviceTest.java#L783) | 未执行 | 通过 C06.1（4 次），后续中断 | 通过 F11.1（3 次） |
| [`AppearanceNavigationDeviceTest#floatingToolbarWidthFollowsOrientationAndTabletSize`](../app/src/androidTest/java/dev/picbranch/AppearanceNavigationDeviceTest.java#L840) | 未执行 | 未执行 | 通过 F11.2 |
| [`AppearanceNavigationDeviceTest#inlineFontChoiceAndSettingsScrollSurviveRecreation`](../app/src/androidTest/java/dev/picbranch/AppearanceNavigationDeviceTest.java#L1059) | 未执行 | 未执行 | 未执行 |
| [`AppearanceNavigationDeviceTest#horizontalSwipeMovesOneTabAndKeepsOnlyOnePageVisible`](../app/src/androidTest/java/dev/picbranch/AppearanceNavigationDeviceTest.java#L1110) | 未执行 | 未执行 | 未执行 |

#### BrowseSelectionDeviceTest（3）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`BrowseSelectionDeviceTest#homeSelectionClearsOnTabChangeAndTapsOpenAlbumsAgain`](../app/src/androidTest/java/dev/picbranch/BrowseSelectionDeviceTest.java#L101) | 通过 P03.3 | 通过 C10.11（3 次） | 通过 F22.1（4 次） |
| [`BrowseSelectionDeviceTest#explorerSelectionKeepsSearchAndTapsOpenTheDirectoryAfterExit`](../app/src/androidTest/java/dev/picbranch/BrowseSelectionDeviceTest.java#L163) | 通过 P03.1 | 通过 C10.9（3 次） | 通过 F19.1（3 次） |
| [`BrowseSelectionDeviceTest#homePhotoFeedKeepsSearchAndOpensThePhotoAfterSelection`](../app/src/androidTest/java/dev/picbranch/BrowseSelectionDeviceTest.java#L223) | 通过 P03.2 | 通过 C10.10（3 次） | 通过 F19.2（3 次） |

#### CleanupFixtureTest（1）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`CleanupFixtureTest#forgetAcceptanceLocations`](../app/src/androidTest/java/dev/picbranch/CleanupFixtureTest.java#L15) | 未执行 | 未执行 | 未执行 |

#### CompactAppearanceDeviceTest（3）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`CompactAppearanceDeviceTest#fontStripIsOneRowAndScrollsOnANarrowWidth`](../app/src/androidTest/java/dev/picbranch/CompactAppearanceDeviceTest.java#L53) | 未执行 | 未执行 | 未执行 |
| [`CompactAppearanceDeviceTest#sevenFixedAccentsAppearBesideTheSystemChoice`](../app/src/androidTest/java/dev/picbranch/CompactAppearanceDeviceTest.java#L95) | 未执行 | 未执行 | 未执行 |
| [`CompactAppearanceDeviceTest#backgroundKeepsItsPreviewSizeAndFollowsGlobalSpacing`](../app/src/androidTest/java/dev/picbranch/CompactAppearanceDeviceTest.java#L123) | 未执行 | 未执行 | 未执行 |

#### DisplayFieldProfilesDeviceTest（6）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`DisplayFieldProfilesDeviceTest#homeLocationDefaultsToVisibleOnlyInDetails`](../app/src/androidTest/java/dev/picbranch/DisplayFieldProfilesDeviceTest.java#L26) | 未执行 | 通过 C01.2 | 通过 F15.2 |
| [`DisplayFieldProfilesDeviceTest#homeCopiesExplicitLegacyFieldsThenEditsTheChosenMode`](../app/src/androidTest/java/dev/picbranch/DisplayFieldProfilesDeviceTest.java#L41) | 未执行 | 通过 C01.1 | 通过 F15.1 |
| [`DisplayFieldProfilesDeviceTest#explorerCopiesLegacyNameAndExtensionIntoTwoSeparateLayouts`](../app/src/androidTest/java/dev/picbranch/DisplayFieldProfilesDeviceTest.java#L68) | 未执行 | 通过 C01.4 | 通过 F15.4 |
| [`DisplayFieldProfilesDeviceTest#thumbnailFillsAHeightDrivenByTheTextButKeepsItsWidth`](../app/src/androidTest/java/dev/picbranch/DisplayFieldProfilesDeviceTest.java#L98) | 未执行 | 通过 C01.5 | 通过 F15.5 |
| [`DisplayFieldProfilesDeviceTest#detailedPreviewsLeaveRoomForACompleteSquareBeforeShowingARow`](../app/src/androidTest/java/dev/picbranch/DisplayFieldProfilesDeviceTest.java#L163) | 未执行 | 通过 C01.6 | 通过 F15.6 |
| [`DisplayFieldProfilesDeviceTest#explorerPreviewUsesExactlyOneGapBetweenCompleteListRows`](../app/src/androidTest/java/dev/picbranch/DisplayFieldProfilesDeviceTest.java#L198) | 未执行 | 通过 C01.3 | 通过 F15.3 |

#### DisplaySettingsIconsDeviceTest（8）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`DisplaySettingsIconsDeviceTest#settingsDestinationsUseDistinctIconsInBrowsingAndSearch`](../app/src/androidTest/java/dev/picbranch/DisplaySettingsIconsDeviceTest.java#L50) | 未执行 | 通过 C05.31 | 未执行 |
| [`DisplaySettingsIconsDeviceTest#homeAndExplorerKeepSemanticIconsAndPreviewsInBothModes`](../app/src/androidTest/java/dev/picbranch/DisplaySettingsIconsDeviceTest.java#L107) | 未执行 | 通过 C05.34 | 未执行 |
| [`DisplaySettingsIconsDeviceTest#folderMarkerDraftFollowsBothExplorerPreviews`](../app/src/androidTest/java/dev/picbranch/DisplaySettingsIconsDeviceTest.java#L118) | 未执行 | 通过 C05.28 | 未执行 |
| [`DisplaySettingsIconsDeviceTest#homeAndExplorerPreviewsFollowColumnsAndListDensity`](../app/src/androidTest/java/dev/picbranch/DisplaySettingsIconsDeviceTest.java#L165) | 未执行 | 通过 C05.29 | 未执行 |
| [`DisplaySettingsIconsDeviceTest#shortDialogsKeepTheirPreviewAndLastEditorReachable`](../app/src/androidTest/java/dev/picbranch/DisplaySettingsIconsDeviceTest.java#L216) | 未执行 | 通过 C05.30 | 未执行 |
| [`DisplaySettingsIconsDeviceTest#gridSpacingKeepsThePreviewAndControlsInPlace`](../app/src/androidTest/java/dev/picbranch/DisplaySettingsIconsDeviceTest.java#L248) | 未执行 | 通过 C05.27 | 未执行 |
| [`DisplaySettingsIconsDeviceTest#textEffectIsEditableInSettingsAndInSearch`](../app/src/androidTest/java/dev/picbranch/DisplaySettingsIconsDeviceTest.java#L303) | 未执行 | 通过 C05.32 | 未执行 |
| [`DisplaySettingsIconsDeviceTest#globalTextEffectUpdatesBothThumbnailPreviewsAndPreservesExplorerDraft`](../app/src/androidTest/java/dev/picbranch/DisplaySettingsIconsDeviceTest.java#L342) | 未执行 | 通过 C05.33 | 未执行 |

#### ExplorerCaptionDeviceTest（9）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`ExplorerCaptionDeviceTest#gridMovesACompleteTimestampToTheNextLineAndPacksItAgainWhenWidened`](../app/src/androidTest/java/dev/picbranch/ExplorerCaptionDeviceTest.java#L35) | 未执行 | 通过 C01.15 | 通过 F15.15 |
| [`ExplorerCaptionDeviceTest#largeTextUsesShorterCompleteDateValuesInNarrowerColumns`](../app/src/androidTest/java/dev/picbranch/ExplorerCaptionDeviceTest.java#L53) | 未执行 | 通过 C01.14 | 通过 F15.14 |
| [`ExplorerCaptionDeviceTest#compactOverlayKeepsACompleteTitleLineEvenWhenMetadataPrecedesIt`](../app/src/androidTest/java/dev/picbranch/ExplorerCaptionDeviceTest.java#L81) | 未执行 | 通过 C01.8 | 通过 F15.8 |
| [`ExplorerCaptionDeviceTest#overlayWithoutTitleDoesNotShowPartOfTheSecondMetadataLine`](../app/src/androidTest/java/dev/picbranch/ExplorerCaptionDeviceTest.java#L109) | 未执行 | 通过 C01.12 | 通过 F15.12 |
| [`ExplorerCaptionDeviceTest#reorderingMovesTheLocationAndDoesNotLeaveRowsBehind`](../app/src/androidTest/java/dev/picbranch/ExplorerCaptionDeviceTest.java#L136) | 未执行 | 通过 C01.7 | 通过 F15.7 |
| [`ExplorerCaptionDeviceTest#listKeepsTheOriginalFullLabelAndFieldOrder`](../app/src/androidTest/java/dev/picbranch/ExplorerCaptionDeviceTest.java#L154) | 未执行 | 通过 C01.11 | 通过 F15.11 |
| [`ExplorerCaptionDeviceTest#photoTitleAndMetadataUseATightTextShadow`](../app/src/androidTest/java/dev/picbranch/ExplorerCaptionDeviceTest.java#L169) | 未执行 | 通过 C01.10 | 通过 F15.10 |
| [`ExplorerCaptionDeviceTest#photoTitleAndMetadataSwitchEffectsWithoutRebinding`](../app/src/androidTest/java/dev/picbranch/ExplorerCaptionDeviceTest.java#L184) | 未执行 | 通过 C01.13 | 通过 F15.13 |
| [`ExplorerCaptionDeviceTest#outlineOnAnOverflowingTitleFadesAtTheSameEdgeAsTheFill`](../app/src/androidTest/java/dev/picbranch/ExplorerCaptionDeviceTest.java#L215) | 未执行 | 通过 C01.9 | 通过 F15.9 |

#### ExplorerDisplayTest（6）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`ExplorerDisplayTest#globalDefaultsResetShelfAndViewsWhileKeepingAlbumMemory`](../app/src/androidTest/java/dev/picbranch/ExplorerDisplayTest.java#L21) | 未执行 | 通过 C01.19 | 通过 F15.19 |
| [`ExplorerDisplayTest#migratesBothExplorerTextStrengthsOnlyOnce`](../app/src/androidTest/java/dev/picbranch/ExplorerDisplayTest.java#L73) | 未执行 | 通过 C01.16 | 通过 F15.16 |
| [`ExplorerDisplayTest#migratesSharedSizesIntoFourIndependentModes`](../app/src/androidTest/java/dev/picbranch/ExplorerDisplayTest.java#L100) | 未执行 | 通过 C01.17 | 通过 F15.17 |
| [`ExplorerDisplayTest#historyDatePickerShowsTwoDigitsButKeepsTheSelectedYear`](../app/src/androidTest/java/dev/picbranch/ExplorerDisplayTest.java#L130) | 未执行 | 通过 C01.18 | 通过 F15.18 |
| [`ExplorerDisplayTest#firstOpenUsesDefaultsAndAllFieldsCanBeHidden`](../app/src/androidTest/java/dev/picbranch/ExplorerDisplayTest.java#L152) | 未执行 | 通过 C01.20 | 通过 F15.20 |
| [`ExplorerDisplayTest#extensionIsPartOfTheFileTitleOnlyWhenSelected`](../app/src/androidTest/java/dev/picbranch/ExplorerDisplayTest.java#L219) | 未执行 | 通过 C01.21 | 通过 F15.21 |

#### ExplorerNavigationTest（10）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`ExplorerNavigationTest#fileOperationResultIsDeliveredOnlyToTheCurrentScreen`](../app/src/androidTest/java/dev/picbranch/ExplorerNavigationTest.java#L69) | 未执行 | 通过 C09.15 | 通过 F14.5 |
| [`ExplorerNavigationTest#folderAndViewerBackPreserveLocationAndDeepPagesSurviveLayoutSwitch`](../app/src/androidTest/java/dev/picbranch/ExplorerNavigationTest.java#L101) | 未执行 | 失败 C09.16 | 通过 F14.6 |
| [`ExplorerNavigationTest#traversalActionIsHiddenInSystemAlbumsAndCoverSelection`](../app/src/androidTest/java/dev/picbranch/ExplorerNavigationTest.java#L279) | 未执行 | 通过 C09.17 | 通过 F14.7 |
| [`ExplorerNavigationTest#legacyDisplayDraftRestoresBothLayoutsWithoutSaving`](../app/src/androidTest/java/dev/picbranch/ExplorerNavigationTest.java#L330) | 未执行 | 通过 C09.20 | 未执行 |
| [`ExplorerNavigationTest#directoryShowsFilesWhileVideoTraversalAndMetadataAreOptional`](../app/src/androidTest/java/dev/picbranch/ExplorerNavigationTest.java#L360) | 未执行 | 失败 C09.19 | 失败 F25.1（2 次） |
| [`ExplorerNavigationTest#listGapSurvivesDensityEditsTallDetailsAndReturningFromTheGrid`](../app/src/androidTest/java/dev/picbranch/ExplorerNavigationTest.java#L698) | 未执行 | 通过 C09.13 | 通过 F14.3 |
| [`ExplorerNavigationTest#toolbarShadowSurvivesBrowseBreadcrumbAndSearch`](../app/src/androidTest/java/dev/picbranch/ExplorerNavigationTest.java#L820) | 未执行 | 通过 C09.18 | 通过 F14.8 |
| [`ExplorerNavigationTest#compactExplorerToolbarKeepsSearchAndScanCancelReachable`](../app/src/androidTest/java/dev/picbranch/ExplorerNavigationTest.java#L953) | 未执行 | 通过 C09.12（3 次） | 通过 F14.2（2 次） |
| [`ExplorerNavigationTest#compactPathKeepsTheCurrentFolderAndEveryAncestorReachable`](../app/src/androidTest/java/dev/picbranch/ExplorerNavigationTest.java#L1119) | 未执行 | 通过 C09.14 | 通过 F14.4 |
| [`ExplorerNavigationTest#searchKeepsCurrentScopeAndViewerOrder`](../app/src/androidTest/java/dev/picbranch/ExplorerNavigationTest.java#L1276) | 未执行 | 失败 C09.11 | 通过 F20.2（2 次） |

#### ExplorerStartupTest（10）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`ExplorerStartupTest#folderOnlyRootAppearsBeforeItsFirstSubtreeReturns`](../app/src/androidTest/java/dev/picbranch/ExplorerStartupTest.java#L69) | 未执行 | 通过 C09.7 | 通过 F16.7 |
| [`ExplorerStartupTest#firstPhotoIsPublishedEvenWhenAnEarlierFileWasAlreadyVisible`](../app/src/androidTest/java/dev/picbranch/ExplorerStartupTest.java#L87) | 未执行 | 通过 C09.9 | 通过 F16.9 |
| [`ExplorerStartupTest#emptyFolderKeepsItsShadowOnTheCenteredNote`](../app/src/androidTest/java/dev/picbranch/ExplorerStartupTest.java#L102) | 未执行 | 通过 C09.1 | 通过 F16.1 |
| [`ExplorerStartupTest#coldFolderRowsGainTheirDescendantCoverBeforeScanningCompletes`](../app/src/androidTest/java/dev/picbranch/ExplorerStartupTest.java#L127) | 未执行 | 通过 C09.4 | 通过 F16.4 |
| [`ExplorerStartupTest#confirmedDeleteKeepsOtherFoldersUsableAndClearsPendingStateOnFailure`](../app/src/androidTest/java/dev/picbranch/ExplorerStartupTest.java#L158) | 未执行 | 通过 C09.3 | 通过 F16.3 |
| [`ExplorerStartupTest#committedDirectoryDeleteHidesTheOldRowAndKeepsItsSibling`](../app/src/androidTest/java/dev/picbranch/ExplorerStartupTest.java#L205) | 未执行 | 通过 C09.8 | 通过 F16.8 |
| [`ExplorerStartupTest#customFileAndVideoMenusKeepTheirActionsAndRequireDeletionConfirmation`](../app/src/androidTest/java/dev/picbranch/ExplorerStartupTest.java#L232) | 未执行 | 通过 C09.2 | 通过 F16.2 |
| [`ExplorerStartupTest#anotherAlbumOpensWhileExifProviderHasNotReturned`](../app/src/androidTest/java/dev/picbranch/ExplorerStartupTest.java#L309) | 未执行 | 通过 C09.6 | 通过 F16.6 |
| [`ExplorerStartupTest#directorySearchRetriesInPlaceAfterIndexBecomesReadable`](../app/src/androidTest/java/dev/picbranch/ExplorerStartupTest.java#L322) | 未执行 | 通过 C09.10 | 通过 F16.10 |
| [`ExplorerStartupTest#systemAlbumDropsStaleRowsOnFailureAndRetriesItsOriginalSearch`](../app/src/androidTest/java/dev/picbranch/ExplorerStartupTest.java#L360) | 未执行 | 通过 C09.5 | 通过 F16.5 |

#### FixtureGrantTest（1）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`FixtureGrantTest#selectKnownFolderFromSystemPicker`](../app/src/androidTest/java/dev/picbranch/FixtureGrantTest.java#L43) | 未执行 | 未执行 | 未执行 |

#### FontRowsDeviceTest（1）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`FontRowsDeviceTest#fontWalkSkipsStableRowsAndStylesNewAttachments`](../app/src/androidTest/java/dev/picbranch/FontRowsDeviceTest.java#L17) | 未执行 | 通过 C05.35 | 未执行 |

#### GalleryAnchorDeviceTest（2）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`GalleryAnchorDeviceTest#temporaryMediaLookupFailureKeepsTheRequestedPictureForRetry`](../app/src/androidTest/java/dev/picbranch/GalleryAnchorDeviceTest.java#L27) | 未执行 | 通过 C10.6（2 次） | 通过 F12.6 |
| [`GalleryAnchorDeviceTest#confirmedMissingPhotoStillReturnsToExplorer`](../app/src/androidTest/java/dev/picbranch/GalleryAnchorDeviceTest.java#L56) | 未执行 | 通过 C10.7（2 次） | 通过 F12.7 |

#### GalleryPerfTest（1）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`GalleryPerfTest#coldWarmAndScroll`](../app/src/androidTest/java/dev/picbranch/GalleryPerfTest.java#L91) | 未执行 | 未执行 | 未执行 |

#### HomeAlbumLabelTest（4）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`HomeAlbumLabelTest#readingProgressRequiresTheCountField`](../app/src/androidTest/java/dev/picbranch/HomeAlbumLabelTest.java#L9) | 未执行 | 通过 C01.25 | 通过 F15.25 |
| [`HomeAlbumLabelTest#noReadingMarkLeavesOnlyTheOptionalCount`](../app/src/androidTest/java/dev/picbranch/HomeAlbumLabelTest.java#L17) | 未执行 | 通过 C01.23 | 通过 F15.23 |
| [`HomeAlbumLabelTest#combinedLabelUsesTheScopeOfTheStoredMark`](../app/src/androidTest/java/dev/picbranch/HomeAlbumLabelTest.java#L22) | 未执行 | 通过 C01.24 | 通过 F15.24 |
| [`HomeAlbumLabelTest#storedTotalStillWorksBeforeTheAlbumCountIsAvailable`](../app/src/androidTest/java/dev/picbranch/HomeAlbumLabelTest.java#L27) | 未执行 | 通过 C01.22 | 通过 F15.22 |

#### HomeBackgroundDeviceTest（2）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`HomeBackgroundDeviceTest#bothFloatingBarsSampleWallpaperChanges`](../app/src/androidTest/java/dev/picbranch/HomeBackgroundDeviceTest.java#L35) | 未执行 | 未执行 | 未执行 |
| [`HomeBackgroundDeviceTest#settingsImportsReplacesAndResetsThePersistedHomeBackground`](../app/src/androidTest/java/dev/picbranch/HomeBackgroundDeviceTest.java#L90) | 未执行 | 未执行 | 未执行 |

#### HomeDisplayOptionsTest（5）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`HomeDisplayOptionsTest#launcherAndSettingsEditTheSameAppearanceAndMigrateOneToOneZoom`](../app/src/androidTest/java/dev/picbranch/HomeDisplayOptionsTest.java#L40) | 未执行 | 未执行 | 通过 F17.6 |
| [`HomeDisplayOptionsTest#homeAndExplorerUseIdenticalThumbnailPreviews`](../app/src/androidTest/java/dev/picbranch/HomeDisplayOptionsTest.java#L165) | 未执行 | 未执行 | 未执行 |
| [`HomeDisplayOptionsTest#completeCoversSelectAutoColorByDefaultAndRememberManualFill`](../app/src/androidTest/java/dev/picbranch/HomeDisplayOptionsTest.java#L188) | 未执行 | 未执行 | 通过 F17.4 |
| [`HomeDisplayOptionsTest#homeAndExplorerShareFiveTextPresetsWithIndependentValues`](../app/src/androidTest/java/dev/picbranch/HomeDisplayOptionsTest.java#L240) | 未执行 | 未执行 | 失败 F24.1（2 次） |
| [`HomeDisplayOptionsTest#draggingAFieldChangesTheSavedCoverOrder`](../app/src/androidTest/java/dev/picbranch/HomeDisplayOptionsTest.java#L334) | 未执行 | 未执行 | 未完成 F27.1（2 次） |

#### HomeModeTest（1）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`HomeModeTest#bothHomeViewsOpenTheSameExplorerEvenWithABookmark`](../app/src/androidTest/java/dev/picbranch/HomeModeTest.java#L28) | 未执行 | 未执行 | 未执行 |

#### HomeSearchDeviceTest（6）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`HomeSearchDeviceTest#systemAndCustomAlbumsFilterVisibleTitlesAndLocationsSeparately`](../app/src/androidTest/java/dev/picbranch/HomeSearchDeviceTest.java#L33) | 未执行 | 未执行 | 通过 F13.5 |
| [`HomeSearchDeviceTest#historySearchKeepsGroupingAndExcludesUnavailableRecords`](../app/src/androidTest/java/dev/picbranch/HomeSearchDeviceTest.java#L65) | 未执行 | 未执行 | 通过 F13.4 |
| [`HomeSearchDeviceTest#settingSearchRestoresInputAndMatchesSynonymsAndSectionsFromBothEntries`](../app/src/androidTest/java/dev/picbranch/HomeSearchDeviceTest.java#L123) | 未执行 | 未完成 C09.22 | 通过 F13.2 |
| [`HomeSearchDeviceTest#historyRestoresVisiblePhotoAfterAlbumReorderAndSearchRecreation`](../app/src/androidTest/java/dev/picbranch/HomeSearchDeviceTest.java#L162) | 未执行 | 未执行 | 通过 F13.6 |
| [`HomeSearchDeviceTest#revokedTreeHidesWarmCoverAndHistoryUntilTheGrantReturns`](../app/src/androidTest/java/dev/picbranch/HomeSearchDeviceTest.java#L231) | 通过 P04.1 | 通过 C09.21 | 通过 F13.1（4 次） |
| [`HomeSearchDeviceTest#sixToolbarActionsFitA320DpHeader`](../app/src/androidTest/java/dev/picbranch/HomeSearchDeviceTest.java#L316) | 未执行 | 未执行 | 通过 F20.1（2 次） |

#### InterfacePresentationDeviceTest（2）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`InterfacePresentationDeviceTest#settingsProfilesChangeTheRealLayoutAndText`](../app/src/androidTest/java/dev/picbranch/InterfacePresentationDeviceTest.java#L25) | 未执行 | 未执行 | 未执行 |
| [`InterfacePresentationDeviceTest#roomyChromeKeepsExplicitEdgeToEdgeAndASmallerDockRadius`](../app/src/androidTest/java/dev/picbranch/InterfacePresentationDeviceTest.java#L61) | 未执行 | 未执行 | 未执行 |

#### PrefsDeviceTest（1）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`PrefsDeviceTest#settingsPersistenceRotationIdentityAndActualPaintColor`](../app/src/androidTest/java/dev/picbranch/PrefsDeviceTest.java#L19) | 通过 P02.58 | 未执行 | 通过 F15.39 |

#### ProgressAndFontTest（1）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`ProgressAndFontTest#stableBookmarksAndIsolatedCustomFontSurviveReopen`](../app/src/androidTest/java/dev/picbranch/ProgressAndFontTest.java#L20) | 通过 P02.59 | 未执行 | 通过 F15.40 |

#### RealAlbumUiTest（1）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`RealAlbumUiTest#realSourceCancelSwipePixelsZoomAndRestore`](../app/src/androidTest/java/dev/picbranch/RealAlbumUiTest.java#L53) | 未执行 | 未执行 | 未执行 |

#### SegmentedChoiceDeviceTest（10）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`SegmentedChoiceDeviceTest#restoreIsSilentAndAUserChoiceUpdatesOneCheckedOption`](../app/src/androidTest/java/dev/picbranch/SegmentedChoiceDeviceTest.java#L33) | 未执行 | 通过 C01.26 | 通过 F15.26 |
| [`SegmentedChoiceDeviceTest#compactPairHasNonoverlappingTouchTargetsInBothDirections`](../app/src/androidTest/java/dev/picbranch/SegmentedChoiceDeviceTest.java#L79) | 未执行 | 通过 C01.29 | 通过 F15.29 |
| [`SegmentedChoiceDeviceTest#toolbarPressUsesTheWholeSelectionAndKeepsItsRimThin`](../app/src/androidTest/java/dev/picbranch/SegmentedChoiceDeviceTest.java#L99) | 未执行 | 通过 C01.28 | 通过 F15.28 |
| [`SegmentedChoiceDeviceTest#toolbarUsesAThinnerRimAndATopHighlightWithoutChangingItsFootprint`](../app/src/androidTest/java/dev/picbranch/SegmentedChoiceDeviceTest.java#L138) | 未执行 | 通过 C01.35 | 通过 F15.35 |
| [`SegmentedChoiceDeviceTest#narrowLabelsWrapAndKeepSingleSelectionSemantics`](../app/src/androidTest/java/dev/picbranch/SegmentedChoiceDeviceTest.java#L178) | 未执行 | 通过 C01.32 | 通过 F15.32 |
| [`SegmentedChoiceDeviceTest#displayModeUsesTheSettingsRippleWithinEachOptionContour`](../app/src/androidTest/java/dev/picbranch/SegmentedChoiceDeviceTest.java#L203) | 未执行 | 通过 C01.27 | 通过 F15.27 |
| [`SegmentedChoiceDeviceTest#horizontalScrollMeasuresNaturalLabelWidths`](../app/src/androidTest/java/dev/picbranch/SegmentedChoiceDeviceTest.java#L240) | 未执行 | 通过 C01.30 | 通过 F15.30 |
| [`SegmentedChoiceDeviceTest#detachedSelectionAndResizePlaceTheAccentUnderTheCurrentOption`](../app/src/androidTest/java/dev/picbranch/SegmentedChoiceDeviceTest.java#L254) | 未执行 | 通过 C01.33 | 通过 F15.33 |
| [`SegmentedChoiceDeviceTest#translucentFillCoversTheOuterHalfOfTheRimInBothThemes`](../app/src/androidTest/java/dev/picbranch/SegmentedChoiceDeviceTest.java#L276) | 未执行 | 通过 C01.31 | 通过 F15.31 |
| [`SegmentedChoiceDeviceTest#retargetingAPartlyMovedPlateKeepsItsFillAndRimTogether`](../app/src/androidTest/java/dev/picbranch/SegmentedChoiceDeviceTest.java#L306) | 未执行 | 通过 C01.34 | 通过 F15.34 |

#### SettingsCatalogNavigationTest（1）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`SettingsCatalogNavigationTest#indexedSettingsResolveInBothDisplayModesAndEveryPanel`](../app/src/androidTest/java/dev/picbranch/SettingsCatalogNavigationTest.java#L28) | 未执行 | 通过 C05.26 | 未执行 |

#### SettingsControlsRegressionTest（3）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`SettingsControlsRegressionTest#scanThreadSliderCommitsKeyboardAndAccessibility`](../app/src/androidTest/java/dev/picbranch/SettingsControlsRegressionTest.java#L22) | 通过 P05.1 | 未执行 | 通过 F17.1 |
| [`SettingsControlsRegressionTest#searchSwitchPersistsChangesFromTheNativeCheckedListener`](../app/src/androidTest/java/dev/picbranch/SettingsControlsRegressionTest.java#L61) | 通过 P05.2 | 未执行 | 通过 F17.2 |
| [`SettingsControlsRegressionTest#labeledSegmentsShrinkAfterWideLayout`](../app/src/androidTest/java/dev/picbranch/SettingsControlsRegressionTest.java#L81) | 通过 P05.3 | 未执行 | 通过 F17.3 |

#### SettingsDeviceTest（8）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`SettingsDeviceTest#settingsChoiceFamiliesUseTheAnimatedRadioGroup`](../app/src/androidTest/java/dev/picbranch/SettingsDeviceTest.java#L41) | 未执行 | 通过 C05.7 | 未执行 |
| [`SettingsDeviceTest#browsingGroupsShareOneSurfaceAndKeepPanelAndSearchActionsIndependent`](../app/src/androidTest/java/dev/picbranch/SettingsDeviceTest.java#L67) | 未执行 | 通过 C05.4 | 未执行 |
| [`SettingsDeviceTest#shortChoicesAreDirectSearchableAndSyncWithPreferences`](../app/src/androidTest/java/dev/picbranch/SettingsDeviceTest.java#L112) | 未执行 | 通过 C05.8 | 未执行 |
| [`SettingsDeviceTest#orientationChoicesHaveIconsOnOneScrollableRowAndKeepStoredValues`](../app/src/androidTest/java/dev/picbranch/SettingsDeviceTest.java#L194) | 未执行 | 通过 C05.5 | 未执行 |
| [`SettingsDeviceTest#browsingIllustrationsFollowEachScreensPreferencesInPlace`](../app/src/androidTest/java/dev/picbranch/SettingsDeviceTest.java#L272) | 未执行 | 通过 C05.2 | 未执行 |
| [`SettingsDeviceTest#modeChoicesSaveAndAdjustmentsResetOnScreen`](../app/src/androidTest/java/dev/picbranch/SettingsDeviceTest.java#L319) | 未执行 | 通过 C05.1 | 未执行 |
| [`SettingsDeviceTest#singleTapShortcutKeepsCustomActionsUntilAnOptionIsChosen`](../app/src/androidTest/java/dev/picbranch/SettingsDeviceTest.java#L375) | 未执行 | 通过 C05.6 | 未执行 |
| [`SettingsDeviceTest#videoSpeedCanCancelAndResetBeforePlaybackIsReady`](../app/src/androidTest/java/dev/picbranch/SettingsDeviceTest.java#L459) | 未执行 | 通过 C05.3 | 未执行 |

#### SettingsDialogSpacingDeviceTest（6）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`SettingsDialogSpacingDeviceTest#threeActionsStayOnOneRowAndLeaveTheDialogBodyScrollable`](../app/src/androidTest/java/dev/picbranch/SettingsDialogSpacingDeviceTest.java#L48) | 未执行 | 通过 C05.10 | 未执行 |
| [`SettingsDialogSpacingDeviceTest#veryNarrowRtlFooterSharesWidthWithoutWrapping`](../app/src/androidTest/java/dev/picbranch/SettingsDialogSpacingDeviceTest.java#L113) | 未执行 | 通过 C05.9 | 未执行 |
| [`SettingsDialogSpacingDeviceTest#wideningTheSameDialogRestoresUncompressedLabels`](../app/src/androidTest/java/dev/picbranch/SettingsDialogSpacingDeviceTest.java#L139) | 未执行 | 通过 C05.13 | 未执行 |
| [`SettingsDialogSpacingDeviceTest#nativeChoiceUsesTheCompactSettingsTitleAndDivider`](../app/src/androidTest/java/dev/picbranch/SettingsDialogSpacingDeviceTest.java#L167) | 未执行 | 通过 C05.12 | 未执行 |
| [`SettingsDialogSpacingDeviceTest#sortDialogAppliesItsDefaultOnlyAfterConfirmation`](../app/src/androidTest/java/dev/picbranch/SettingsDialogSpacingDeviceTest.java#L189) | 未执行 | 通过 C05.14 | 未执行 |
| [`SettingsDialogSpacingDeviceTest#changingSpacingInSearchRestoresTheUnfilteredScrollAnchor`](../app/src/androidTest/java/dev/picbranch/SettingsDialogSpacingDeviceTest.java#L237) | 未执行 | 通过 C05.11 | 未执行 |

#### SettingsSearchCatalogTest（9）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`SettingsSearchCatalogTest#searchKeysSurviveLocaleChangesAndUseLocalizedAliases`](../app/src/androidTest/java/dev/picbranch/SettingsSearchCatalogTest.java#L44) | 通过 P02.49 | 未执行 | 通过 F15.42 |
| [`SettingsSearchCatalogTest#typographyFindsFourSpecificControlsAndSupportsModeContext`](../app/src/androidTest/java/dev/picbranch/SettingsSearchCatalogTest.java#L52) | 通过 P02.51 | 未执行 | 通过 F15.44 |
| [`SettingsSearchCatalogTest#categoryAndModeOnlyQueriesResolveToPanelEntrances`](../app/src/androidTest/java/dev/picbranch/SettingsSearchCatalogTest.java#L69) | 通过 P02.55 | 未执行 | 通过 F15.48 |
| [`SettingsSearchCatalogTest#exclusiveLayoutControlsDoNotAppearInTheOtherMode`](../app/src/androidTest/java/dev/picbranch/SettingsSearchCatalogTest.java#L86) | 通过 P02.48 | 未执行 | 通过 F15.41 |
| [`SettingsSearchCatalogTest#readerAndRenderingResultsUseTheirCanonicalControl`](../app/src/androidTest/java/dev/picbranch/SettingsSearchCatalogTest.java#L93) | 通过 P02.53 | 未执行 | 通过 F15.46 |
| [`SettingsSearchCatalogTest#presetsAndGroupTitlesLandOnAnExistingOwner`](../app/src/androidTest/java/dev/picbranch/SettingsSearchCatalogTest.java#L105) | 通过 P02.52 | 未执行 | 通过 F15.45 |
| [`SettingsSearchCatalogTest#sameTitleResultsKeepTheirScopeAndCanonicalIds`](../app/src/androidTest/java/dev/picbranch/SettingsSearchCatalogTest.java#L116) | 通过 P02.50 | 未执行 | 通过 F15.43 |
| [`SettingsSearchCatalogTest#titleMatchRanksAheadOfPrefixesAliasesAndPaths`](../app/src/androidTest/java/dev/picbranch/SettingsSearchCatalogTest.java#L126) | 通过 P02.54 | 未执行 | 通过 F15.47 |
| [`SettingsSearchCatalogTest#dependentAndVirtualizedControlsHaveVisibleFallbacks`](../app/src/androidTest/java/dev/picbranch/SettingsSearchCatalogTest.java#L137) | 通过 P02.56 | 未执行 | 通过 F15.49 |

#### SettingsSearchDeviceTest（11）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`SettingsSearchDeviceTest#fontSearchFindsChildrenAndOpensTheRequestedMode`](../app/src/androidTest/java/dev/picbranch/SettingsSearchDeviceTest.java#L31) | 未执行 | 通过 C05.19 | 未执行 |
| [`SettingsSearchDeviceTest#readerSearchOpensTheActualControlAndShowsAnEmptyResult`](../app/src/androidTest/java/dev/picbranch/SettingsSearchDeviceTest.java#L84) | 未执行 | 通过 C06.8（2 次） | 未执行 |
| [`SettingsSearchDeviceTest#screenTimeoutSearchTogglesKeepScreenOnDirectly`](../app/src/androidTest/java/dev/picbranch/SettingsSearchDeviceTest.java#L125) | 未执行 | 通过 C05.23 | 未执行 |
| [`SettingsSearchDeviceTest#panelAliasesAndModeOnlyQueriesReachTheirActualPanels`](../app/src/androidTest/java/dev/picbranch/SettingsSearchDeviceTest.java#L140) | 未执行 | 通过 C05.20 | 未执行 |
| [`SettingsSearchDeviceTest#optionValuesSearchTheirOwningSettingAndShowTheCurrentValue`](../app/src/androidTest/java/dev/picbranch/SettingsSearchDeviceTest.java#L181) | 未执行 | 通过 C05.18 | 未执行 |
| [`SettingsSearchDeviceTest#duplicateNamesRetainDistinctPathsAtNarrowWidths`](../app/src/androidTest/java/dev/picbranch/SettingsSearchDeviceTest.java#L242) | 未执行 | 通过 C05.25 | 未执行 |
| [`SettingsSearchDeviceTest#prerequisiteTextTracksTheRealSettingWhileSearching`](../app/src/androidTest/java/dev/picbranch/SettingsSearchDeviceTest.java#L290) | 未执行 | 通过 C05.17 | 未执行 |
| [`SettingsSearchDeviceTest#independentSwitchCanBeChangedInSearchAndInItsOriginalSection`](../app/src/androidTest/java/dev/picbranch/SettingsSearchDeviceTest.java#L321) | 未执行 | 通过 C05.21 | 未执行 |
| [`SettingsSearchDeviceTest#globalResetMovesThroughTheOriginalConfirmation`](../app/src/androidTest/java/dev/picbranch/SettingsSearchDeviceTest.java#L345) | 未执行 | 通过 C05.15 | 未执行 |
| [`SettingsSearchDeviceTest#explorerDraftReopensFromSettingsAndSearchWithoutPublishing`](../app/src/androidTest/java/dev/picbranch/SettingsSearchDeviceTest.java#L365) | 未执行 | 通过 C05.22 | 未执行 |
| [`SettingsSearchDeviceTest#largerPaletteExpandsItsOriginalChoicesOnDemand`](../app/src/androidTest/java/dev/picbranch/SettingsSearchDeviceTest.java#L417) | 未执行 | 通过 C05.16 | 未执行 |

#### ShelfPresentationTest（1）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`ShelfPresentationTest#sectionSpansCardRatiosOverlayFieldsProgressAndRecycling`](../app/src/androidTest/java/dev/picbranch/ShelfPresentationTest.java#L39) | 未执行 | 未执行 | 未执行 |

#### SystemShelfTest（2）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`SystemShelfTest#deniedAccessShowsCenteredCardOnlyOnSystemShelf`](../app/src/androidTest/java/dev/picbranch/SystemShelfTest.java#L38) | 未执行 | 未执行 | 未执行 |
| [`SystemShelfTest#launchShowsApprovedSystemBucketCoverAndAlbumSpecificProgress`](../app/src/androidTest/java/dev/picbranch/SystemShelfTest.java#L71) | 未执行 | 未执行 | 未执行 |

#### ThemeDeviceTest（7）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`ThemeDeviceTest#homeFollowsSystemAndKeepsItsActions`](../app/src/androidTest/java/dev/picbranch/ThemeDeviceTest.java#L94) | 未执行 | 未执行 | 未执行 |
| [`ThemeDeviceTest#homeOptionsKeepTheBackdropVisible`](../app/src/androidTest/java/dev/picbranch/ThemeDeviceTest.java#L150) | 未执行 | 未执行 | 未执行 |
| [`ThemeDeviceTest#smbDialogRestoresFieldsAndUsesSystemPalette`](../app/src/androidTest/java/dev/picbranch/ThemeDeviceTest.java#L170) | 未执行 | 未执行 | 未执行 |
| [`ThemeDeviceTest#readerAndRenderOptionsUseInlineChoices`](../app/src/androidTest/java/dev/picbranch/ThemeDeviceTest.java#L222) | 未执行 | 未执行 | 未执行 |
| [`ThemeDeviceTest#themeStripStaysOnOneRowAndRevealsItsSelectionAtLargeFontSizes`](../app/src/androidTest/java/dev/picbranch/ThemeDeviceTest.java#L305) | 未执行 | 未执行 | 未执行 |
| [`ThemeDeviceTest#enlargedFontInlineChoicesWrapAndRemainMutuallyExclusive`](../app/src/androidTest/java/dev/picbranch/ThemeDeviceTest.java#L361) | 未执行 | 未执行 | 未执行 |
| [`ThemeDeviceTest#gridAndViewerFollowSystemAcrossRecreation`](../app/src/androidTest/java/dev/picbranch/ThemeDeviceTest.java#L545) | 未执行 | 未执行 | 未执行 |

#### ThumbnailTitleDeviceTest（2）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`ThumbnailTitleDeviceTest#masksOnlyTheLastVisibleLineAndLeavesShortNamesIntact`](../app/src/androidTest/java/dev/picbranch/ThumbnailTitleDeviceTest.java#L18) | 未执行 | 通过 C01.36 | 通过 F15.36 |
| [`ThumbnailTitleDeviceTest#suffixWrapDoesNotFadeTheBasenameBeforeTheTextBoxEdge`](../app/src/androidTest/java/dev/picbranch/ThumbnailTitleDeviceTest.java#L54) | 未执行 | 通过 C01.37 | 通过 F15.37 |

#### ViewingHistoryTest（1）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`ViewingHistoryTest#clearingDateUsesLocalMidnightsAndKeepsOtherRecordsOnReload`](../app/src/androidTest/java/dev/picbranch/ViewingHistoryTest.java#L20) | 通过 P02.57 | 未执行 | 通过 F15.38 |

#### index.DirectoryMigrationTest（1）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`index.DirectoryMigrationTest#preservesOldSlotsAndLearnsOpaqueParentsWithoutGuessingPaths`](../app/src/androidTest/java/dev/picbranch/index/DirectoryMigrationTest.java#L15) | 通过 P02.6 | 通过 C07.1 | 通过 F09.13（2 次） |

#### index.FileExplorerIndexTest（17）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`index.FileExplorerIndexTest#homeFeedPagesFollowOneOrderAndCollapseOnlyProvenAliases`](../app/src/androidTest/java/dev/picbranch/index/FileExplorerIndexTest.java#L39) | 通过 P02.23 | 通过 C07.18 | 通过 F09.30（2 次） |
| [`index.FileExplorerIndexTest#folderDeletionUsesEachSafRootsOwnParentEdges`](../app/src/androidTest/java/dev/picbranch/index/FileExplorerIndexTest.java#L95) | 通过 P02.20 | 通过 C07.15 | 通过 F09.27（2 次） |
| [`index.FileExplorerIndexTest#safAliasDeletionFencesAnUncommittedProviderListing`](../app/src/androidTest/java/dev/picbranch/index/FileExplorerIndexTest.java#L131) | 通过 P02.8 | 通过 C07.3 | 通过 F09.15（2 次） |
| [`index.FileExplorerIndexTest#confirmedLocalDeletionPrunesOnlyItsOpaqueSubtreeAndCompactsSurvivors`](../app/src/androidTest/java/dev/picbranch/index/FileExplorerIndexTest.java#L157) | 通过 P02.22 | 通过 C07.17 | 通过 F09.29（2 次） |
| [`index.FileExplorerIndexTest#deletionFencesAnEnumerationThatReturnsAnOldFolderListing`](../app/src/androidTest/java/dev/picbranch/index/FileExplorerIndexTest.java#L209) | 通过 P02.10 | 通过 C07.5 | 通过 F09.17（2 次） |
| [`index.FileExplorerIndexTest#directoryShowsAllFilesAndTraversalAddsOnlyVideos`](../app/src/androidTest/java/dev/picbranch/index/FileExplorerIndexTest.java#L242) | 通过 P02.17 | 通过 C07.12 | 通过 F09.24（2 次） |
| [`index.FileExplorerIndexTest#folderPreviewsFollowOpaqueParentsChooseAnAlternateAndRespectManualSelection`](../app/src/androidTest/java/dev/picbranch/index/FileExplorerIndexTest.java#L303) | 通过 P02.16 | 通过 C07.11 | 通过 F09.23（2 次） |
| [`index.FileExplorerIndexTest#migrationAndPartialRefreshPreserveRowsWithoutDuplicateFileTypes`](../app/src/androidTest/java/dev/picbranch/index/FileExplorerIndexTest.java#L352) | 通过 P02.19 | 通过 C07.14 | 通过 F09.26（2 次） |
| [`index.FileExplorerIndexTest#v7MixedClassificationRemainsVisibleAfterUpgradeAndAnotherInterruption`](../app/src/androidTest/java/dev/picbranch/index/FileExplorerIndexTest.java#L412) | 通过 P02.13 | 通过 C07.8 | 通过 F09.20（2 次） |
| [`index.FileExplorerIndexTest#nameSearchFollowsTheCurrentScopeAndUsesLiteralWildcards`](../app/src/androidTest/java/dev/picbranch/index/FileExplorerIndexTest.java#L444) | 通过 P02.7 | 通过 C07.2 | 通过 F09.14（2 次） |
| [`index.FileExplorerIndexTest#readyRootFoldersAreCommittedBeforeEnteringTheFirstChild`](../app/src/androidTest/java/dev/picbranch/index/FileExplorerIndexTest.java#L517) | 通过 P02.21 | 通过 C07.16 | 通过 F09.28（2 次） |
| [`index.FileExplorerIndexTest#versionEightMigrationAndBoundedPagesPreserveDirectoryOrdering`](../app/src/androidTest/java/dev/picbranch/index/FileExplorerIndexTest.java#L535) | 通过 P02.11 | 通过 C07.6 | 通过 F09.18（2 次） |
| [`index.FileExplorerIndexTest#metadataFromAnOldGenerationCannotUpdateReplacementRows`](../app/src/androidTest/java/dev/picbranch/index/FileExplorerIndexTest.java#L585) | 通过 P02.9 | 通过 C07.4 | 通过 F09.16（2 次） |
| [`index.FileExplorerIndexTest#confirmedReclassificationLeavesRawSlotsButRemovesTheOldPhotoFromBrowseProjection`](../app/src/androidTest/java/dev/picbranch/index/FileExplorerIndexTest.java#L624) | 通过 P02.18 | 通过 C07.13 | 通过 F09.25（2 次） |
| [`index.FileExplorerIndexTest#rejectedAliasDeletionLeavesBothRootsPendingUntilRescan`](../app/src/androidTest/java/dev/picbranch/index/FileExplorerIndexTest.java#L679) | 通过 P02.12 | 通过 C07.7 | 通过 F09.19（2 次） |
| [`index.FileExplorerIndexTest#byteTotalsKeepLowBitsAndSaturateOnlyAboveLongRange`](../app/src/androidTest/java/dev/picbranch/index/FileExplorerIndexTest.java#L716) | 通过 P02.15 | 通过 C07.10 | 通过 F09.22（2 次） |
| [`index.FileExplorerIndexTest#albumPreviewCountsOnlyVisibleTypesAndSkipsReclassifiedCovers`](../app/src/androidTest/java/dev/picbranch/index/FileExplorerIndexTest.java#L743) | 通过 P02.14 | 通过 C07.9 | 通过 F09.21（2 次） |

#### index.FolderNavigationTest（8）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`index.FolderNavigationTest#actualCaptureTimeOverridesModificationTimeAndIsCached`](../app/src/androidTest/java/dev/picbranch/index/FolderNavigationTest.java#L25) | 通过 P02.29 | 通过 C07.24 | 通过 F09.36（2 次） |
| [`index.FolderNavigationTest#interruptedExifStreamRetriesAfterTheSourceRecovers`](../app/src/androidTest/java/dev/picbranch/index/FolderNavigationTest.java#L60) | 通过 P02.26 | 通过 C07.21 | 通过 F09.33（2 次） |
| [`index.FolderNavigationTest#recursiveSortKeepsPagesAndPositionsInTheSameOrder`](../app/src/androidTest/java/dev/picbranch/index/FolderNavigationTest.java#L122) | 通过 P02.24 | 通过 C07.19 | 通过 F09.31（2 次） |
| [`index.FolderNavigationTest#defaultDirectPhotoOrderMatchesTheDirectory`](../app/src/androidTest/java/dev/picbranch/index/FolderNavigationTest.java#L184) | 通过 P02.25 | 通过 C07.20 | 通过 F09.32（2 次） |
| [`index.FolderNavigationTest#upgradingV5KeepsCaptureTimesAndTheDefaultPageOrder`](../app/src/androidTest/java/dev/picbranch/index/FolderNavigationTest.java#L213) | 通过 P02.27 | 通过 C07.22 | 通过 F09.34（2 次） |
| [`index.FolderNavigationTest#disconnectedCaptureTimeScanLeavesRowsAndStopsQueuedReads`](../app/src/androidTest/java/dev/picbranch/index/FolderNavigationTest.java#L245) | 通过 P02.28 | 通过 C07.23 | 通过 F09.35（2 次） |
| [`index.FolderNavigationTest#upgradingExistingV2DoesNotReorderImageSlotsOrDropParents`](../app/src/androidTest/java/dev/picbranch/index/FolderNavigationTest.java#L273) | 通过 P02.30 | 通过 C07.25 | 通过 F09.37（2 次） |
| [`index.FolderNavigationTest#interleavedRefreshGroupsGapsDeletionAndFullClear`](../app/src/androidTest/java/dev/picbranch/index/FolderNavigationTest.java#L295) | 通过 P02.31 | 通过 C07.26 | 通过 F09.38（2 次） |

#### index.IndexBenchmarkTest（1）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`index.IndexBenchmarkTest#sameManifestWarmRefreshAndDeepPage`](../app/src/androidTest/java/dev/picbranch/index/IndexBenchmarkTest.java#L35) | 通过 P06.1 | 未执行 | 未执行 |

#### index.IndexTest（5）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`index.IndexTest#cachedReopenAndPartialRefreshKeepReachableAndPreviousItems`](../app/src/androidTest/java/dev/picbranch/index/IndexTest.java#L60) | 通过 P02.4 | 通过 C07.30 | 通过 F09.4（2 次） |
| [`index.IndexTest#pruningCompactsMultipleWindowsAndKeepsStableRelativeOrder`](../app/src/androidTest/java/dev/picbranch/index/IndexTest.java#L105) | 通过 P02.2 | 通过 C07.28 | 通过 F09.2（2 次） |
| [`index.IndexTest#cancellationAfterFirstPublishedImageKeepsCacheAndStopsEnumeration`](../app/src/androidTest/java/dev/picbranch/index/IndexTest.java#L133) | 通过 P02.1 | 通过 C07.27 | 通过 F09.1（2 次） |
| [`index.IndexTest#anAlreadyCancelledRefreshCannotInvalidatePreviousGeneration`](../app/src/androidTest/java/dev/picbranch/index/IndexTest.java#L160) | 通过 P02.5 | 通过 C07.31 | 通过 F09.5（2 次） |
| [`index.IndexTest#transportLossStopsQueuedDirectoryRequestsAndPreservesCachedEntries`](../app/src/androidTest/java/dev/picbranch/index/IndexTest.java#L177) | 通过 P02.3 | 通过 C07.29 | 通过 F09.3（2 次） |

#### index.VisiblePhotoIndexTest（7）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`index.VisiblePhotoIndexTest#interruptedKindChangesKeepOneRowAcrossReopenAndReconcileOnFinish`](../app/src/androidTest/java/dev/picbranch/index/VisiblePhotoIndexTest.java#L31) | 未执行 | 通过 C07.35 | 通过 F09.11（2 次） |
| [`index.VisiblePhotoIndexTest#deletingTheConfirmedKindNeverRevivesItsPreviousIdentity`](../app/src/androidTest/java/dev/picbranch/index/VisiblePhotoIndexTest.java#L120) | 未执行 | 通过 C07.33 | 通过 F09.8（2 次） |
| [`index.VisiblePhotoIndexTest#deletionDoesNotFollowAShadowedDirectoryToUnverifiedDescendants`](../app/src/androidTest/java/dev/picbranch/index/VisiblePhotoIndexTest.java#L147) | 未执行 | 未执行 | 通过 F09.10（2 次） |
| [`index.VisiblePhotoIndexTest#staleAliasKindsDisappearWithoutDiscardingUnverifiedChildren`](../app/src/androidTest/java/dev/picbranch/index/VisiblePhotoIndexTest.java#L169) | 未执行 | 未执行 | 通过 F09.7（2 次） |
| [`index.VisiblePhotoIndexTest#v10ChoosesTheLastObservedKindWithoutDroppingUnconfirmedChildren`](../app/src/androidTest/java/dev/picbranch/index/VisiblePhotoIndexTest.java#L207) | 未执行 | 通过 C07.34 | 通过 F09.9（2 次） |
| [`index.VisiblePhotoIndexTest#migratesOnlyTrueConflictsAndSeeksInLogicalPhotoOrder`](../app/src/androidTest/java/dev/picbranch/index/VisiblePhotoIndexTest.java#L237) | 通过 P02.32 | 通过 C07.32 | 通过 F09.6（2 次） |
| [`index.VisiblePhotoIndexTest#directorySummariesFollowCommittedMovesDeletesAndCancelledRefresh`](../app/src/androidTest/java/dev/picbranch/index/VisiblePhotoIndexTest.java#L297) | 通过 P02.33 | 通过 C07.36 | 通过 F09.12（2 次） |

#### render.BackgroundChoicesDeviceTest（1）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`render.BackgroundChoicesDeviceTest#cardsDrawThreeDifferentFillsAndPersistSelection`](../app/src/androidTest/java/dev/picbranch/render/BackgroundChoicesDeviceTest.java#L25) | 未执行 | 未执行 | 未执行 |

#### source.DeleteFixtureDeviceTest（6）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`source.DeleteFixtureDeviceTest#systemConfirmationDeletesOnlyFreshOwnedImage`](../app/src/androidTest/java/dev/picbranch/source/DeleteFixtureDeviceTest.java#L90) | 未执行 | 未执行 | 未执行 |
| [`source.DeleteFixtureDeviceTest#android10OwnedMediaUsesAppConfirmation`](../app/src/androidTest/java/dev/picbranch/source/DeleteFixtureDeviceTest.java#L142) | 未执行 | 未执行 | 未执行 |
| [`source.DeleteFixtureDeviceTest#grantedSafTreeDeletesOnlyNewMarkerFile`](../app/src/androidTest/java/dev/picbranch/source/DeleteFixtureDeviceTest.java#L227) | 未执行 | 未执行 | 未执行 |
| [`source.DeleteFixtureDeviceTest#providerCapabilityRejectsFolderOrReadOnlyDocumentBeforeDelete`](../app/src/androidTest/java/dev/picbranch/source/DeleteFixtureDeviceTest.java#L249) | 通过 P02.47 | 未执行 | 通过 F09.53（2 次） |
| [`source.DeleteFixtureDeviceTest#realLoopbackSmbDeletesVerifiedDisposableAndRemovesIndex`](../app/src/androidTest/java/dev/picbranch/source/DeleteFixtureDeviceTest.java#L277) | 未执行 | 未执行 | 未执行 |
| [`source.DeleteFixtureDeviceTest#galleryCancelsThenConfirmsOnlyVerifiedSmbFile`](../app/src/androidTest/java/dev/picbranch/source/DeleteFixtureDeviceTest.java#L296) | 未执行 | 未执行 | 未执行 |

#### source.MediaProjectionDeviceTest（11）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`source.MediaProjectionDeviceTest#partialGrantReductionUsesOneCurrentQueryAndSeparatesVolumesAndPaths`](../app/src/androidTest/java/dev/picbranch/source/MediaProjectionDeviceTest.java#L45) | 通过 P02.38 | 未执行 | 通过 F09.44（2 次） |
| [`source.MediaProjectionDeviceTest#timeSortKeepsItsDirectionWhenProviderRejectsExpressions`](../app/src/androidTest/java/dev/picbranch/source/MediaProjectionDeviceTest.java#L86) | 通过 P02.39 | 未执行 | 通过 F09.45（2 次） |
| [`source.MediaProjectionDeviceTest#libraryAnchorUsesTheFullIdentityAcrossVolumesAndCaptureFallback`](../app/src/androidTest/java/dev/picbranch/source/MediaProjectionDeviceTest.java#L114) | 通过 P02.43 | 未执行 | 通过 F09.49（2 次） |
| [`source.MediaProjectionDeviceTest#lookupReadsOneIdUnderTheAlbumFilter`](../app/src/androidTest/java/dev/picbranch/source/MediaProjectionDeviceTest.java#L144) | 通过 P02.36 | 未执行 | 通过 F09.42（2 次） |
| [`source.MediaProjectionDeviceTest#legacyAndModernPaginationOffsetsAreAppliedExactlyOnce`](../app/src/androidTest/java/dev/picbranch/source/MediaProjectionDeviceTest.java#L164) | 通过 P02.37 | 未执行 | 通过 F09.43（2 次） |
| [`source.MediaProjectionDeviceTest#videoPermissionIsOnlyPartOfTheExplicitMixedRequest`](../app/src/androidTest/java/dev/picbranch/source/MediaProjectionDeviceTest.java#L188) | 通过 P02.42 | 未执行 | 通过 F09.48（2 次） |
| [`source.MediaProjectionDeviceTest#mixedPagesAndPositionsUseTypedUrisInsideTheirOwnAlbum`](../app/src/androidTest/java/dev/picbranch/source/MediaProjectionDeviceTest.java#L195) | 通过 P02.46 | 未执行 | 通过 F09.52（2 次） |
| [`source.MediaProjectionDeviceTest#filteredMediaPagesAndRanksStayInTheirAlbumDuringTimeSortFallback`](../app/src/androidTest/java/dev/picbranch/source/MediaProjectionDeviceTest.java#L249) | 通过 P02.41 | 未执行 | 通过 F09.47（2 次） |
| [`source.MediaProjectionDeviceTest#canceledSearchDoesNotStartTheTimeSortFallback`](../app/src/androidTest/java/dev/picbranch/source/MediaProjectionDeviceTest.java#L296) | 通过 P02.40 | 未执行 | 通过 F09.46（2 次） |
| [`source.MediaProjectionDeviceTest#mixedShelfKeepsVideoOnlyBucketsAndPrefersAnImageCover`](../app/src/androidTest/java/dev/picbranch/source/MediaProjectionDeviceTest.java#L321) | 通过 P02.44 | 未执行 | 通过 F09.50（2 次） |
| [`source.MediaProjectionDeviceTest#oldPlatformPhysicalVolumesKeepIndependentKeys`](../app/src/androidTest/java/dev/picbranch/source/MediaProjectionDeviceTest.java#L343) | 通过 P02.45 | 未执行 | 通过 F09.51（2 次） |

#### source.ScanThreadsDeviceTest（1）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`source.ScanThreadsDeviceTest#compareSharedSessionAtOneTwoFourReaders`](../app/src/androidTest/java/dev/picbranch/source/ScanThreadsDeviceTest.java#L13) | 未执行 | 未执行 | 未执行 |

#### source.Smb3DeviceTest（2）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`source.Smb3DeviceTest#smb311ReadsAndDecodesKnownManifest`](../app/src/androidTest/java/dev/picbranch/source/Smb3DeviceTest.java#L29) | 未执行 | 未执行 | 未执行 |
| [`source.Smb3DeviceTest#smb302ReadsAndDecodesKnownManifest`](../app/src/androidTest/java/dev/picbranch/source/Smb3DeviceTest.java#L33) | 未执行 | 未执行 | 未执行 |

#### source.SourceDeviceTest（3）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`source.SourceDeviceTest#vaultPersistsWithoutPlaintextAndRejectsTamper`](../app/src/androidTest/java/dev/picbranch/source/SourceDeviceTest.java#L32) | 通过 P02.34 | 未执行 | 通过 F09.40（2 次） |
| [`source.SourceDeviceTest#partialProviderStillPublishesLaterSiblingsAndHonorsCancel`](../app/src/androidTest/java/dev/picbranch/source/SourceDeviceTest.java#L78) | 通过 P02.35 | 未执行 | 通过 F09.41（2 次） |
| [`source.SourceDeviceTest#missingSafTypeDiscoversPhotosWithoutOverridingKnownKinds`](../app/src/androidTest/java/dev/picbranch/source/SourceDeviceTest.java#L105) | 未执行 | 未执行 | 通过 F09.39（2 次） |

#### ui.ActualCaptionTest（1）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`ui.ActualCaptionTest#selectedRealImageSuppliesItsPathHeaderBytesAndOrdinal`](../app/src/androidTest/java/dev/picbranch/ui/ActualCaptionTest.java#L30) | 未执行 | 未执行 | 未执行 |

#### ui.AlbumCoverDeviceTest（1）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`ui.AlbumCoverDeviceTest#completeAndCroppedCoverKeepSeparateOfflineRenditions`](../app/src/androidTest/java/dev/picbranch/ui/AlbumCoverDeviceTest.java#L21) | 未执行 | 通过 C02.12 | 通过 F12.11 |

#### ui.DisplayAdjustmentTest（1）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`ui.DisplayAdjustmentTest#viewerFilterPixelsAndStoredQuarterTurnAreIndependentOfFileBytes`](../app/src/androidTest/java/dev/picbranch/ui/DisplayAdjustmentTest.java#L55) | 未执行 | 未执行 | 未执行 |

#### ui.ExifDecodeDeviceTest（5）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`ui.ExifDecodeDeviceTest#largePngLoadsFromNonRewindableSource`](../app/src/androidTest/java/dev/picbranch/ui/ExifDecodeDeviceTest.java#L50) | 通过 P01.7 | 通过 C07.43 | 通过 F10.7（2 次） |
| [`ui.ExifDecodeDeviceTest#pngExifBeforeIdatStillRotates`](../app/src/androidTest/java/dev/picbranch/ui/ExifDecodeDeviceTest.java#L69) | 通过 P01.5 | 通过 C07.41 | 通过 F10.5（2 次） |
| [`ui.ExifDecodeDeviceTest#legacyPngExifAfterIdatStillRotates`](../app/src/androidTest/java/dev/picbranch/ui/ExifDecodeDeviceTest.java#L87) | 通过 P01.6 | 通过 C07.42 | 通过 F10.6（2 次） |
| [`ui.ExifDecodeDeviceTest#largeAnimatedWebpLoadsAndRetainsAnimation`](../app/src/androidTest/java/dev/picbranch/ui/ExifDecodeDeviceTest.java#L100) | 通过 P01.4 | 通过 C07.40 | 通过 F10.4（2 次） |
| [`ui.ExifDecodeDeviceTest#webpExifAfterOddSizedChunkStillRotates`](../app/src/androidTest/java/dev/picbranch/ui/ExifDecodeDeviceTest.java#L124) | 通过 P01.8 | 通过 C07.44 | 通过 F10.8（2 次） |

#### ui.GalleryDeviceTest（2）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`ui.GalleryDeviceTest#compactAndExpandedGridWidthsPreserveScrolledAnchor`](../app/src/androidTest/java/dev/picbranch/ui/GalleryDeviceTest.java#L37) | 未执行 | 通过 C10.5（3 次） | 通过 F12.5 |
| [`ui.GalleryDeviceTest#sameNamedPicturesAcrossFoldersSwipeAndRestoreAfterRecreation`](../app/src/androidTest/java/dev/picbranch/ui/GalleryDeviceTest.java#L84) | 未执行 | 通过 C10.4（3 次） | 通过 F12.4 |

#### ui.HdrWindowTest（1）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`ui.HdrWindowTest#gainMapReachesTheVisibleReaderAndRequestsHdrOnCapableScreen`](../app/src/androidTest/java/dev/picbranch/ui/HdrWindowTest.java#L35) | 未执行 | 通过 C02.1 | 通过 F10.13（2 次） |

#### ui.NativeDecodeDeviceTest（3）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`ui.NativeDecodeDeviceTest#realExifOrientationCanBeBypassed`](../app/src/androidTest/java/dev/picbranch/ui/NativeDecodeDeviceTest.java#L28) | 通过 P01.3 | 通过 C07.39 | 通过 F10.3（2 次） |
| [`ui.NativeDecodeDeviceTest#embeddedWideGamutIsPreservedOnlyWhenSelected`](../app/src/androidTest/java/dev/picbranch/ui/NativeDecodeDeviceTest.java#L47) | 通过 P01.2 | 通过 C07.38 | 通过 F10.2（2 次） |
| [`ui.NativeDecodeDeviceTest#compressedUltraHdrRetainsGainMap`](../app/src/androidTest/java/dev/picbranch/ui/NativeDecodeDeviceTest.java#L60) | 通过 P01.1 | 通过 C07.37 | 通过 F10.1（2 次） |

#### ui.OfflineAlbumTest（1）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`ui.OfflineAlbumTest#reopenTheWarmedFixture`](../app/src/androidTest/java/dev/picbranch/ui/OfflineAlbumTest.java#L40) | 未执行 | 未执行 | 未执行 |

#### ui.PageWindowCancellationTest（2）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`ui.PageWindowCancellationTest#failedBlockWaitsForExplicitRetryWithoutLosingVisibleRows`](../app/src/androidTest/java/dev/picbranch/ui/PageWindowCancellationTest.java#L18) | 未执行 | 通过 C01.39 | 通过 F10.12（2 次） |
| [`ui.PageWindowCancellationTest#stoppingCancelsInFlightReadsWithoutDiscardingBoundRows`](../app/src/androidTest/java/dev/picbranch/ui/PageWindowCancellationTest.java#L54) | 未执行 | 通过 C01.38 | 通过 F10.11（2 次） |

#### ui.PinchAlbumTest（1）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`ui.PinchAlbumTest#secondPointerBeforeDragBelongsToImageAndPreservesPage`](../app/src/androidTest/java/dev/picbranch/ui/PinchAlbumTest.java#L35) | 未执行 | 未执行 | 未执行 |

#### ui.PlaybackSeekBarTest（1）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`ui.PlaybackSeekBarTest#cancelledVideoPreviewRestoresPlaybackAndDiscreteInputStillCommits`](../app/src/androidTest/java/dev/picbranch/ui/PlaybackSeekBarTest.java#L19) | 通过 P05.4 | 未执行 | 通过 F10.10（2 次） |

#### ui.PreviewVersionTest（2）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`ui.PreviewVersionTest#offlineUnversionedPreviewSurvivesNewGenerationAndNewBytesReplaceIt`](../app/src/androidTest/java/dev/picbranch/ui/PreviewVersionTest.java#L30) | 未执行 | 通过 C02.4 | 通过 F23.1（4 次） |
| [`ui.PreviewVersionTest#thumbnailDecodeBoundsCoverBothPanoramaAxesAndKeepOrdinaryFraming`](../app/src/androidTest/java/dev/picbranch/ui/PreviewVersionTest.java#L78) | 未执行 | 通过 C02.3 | 通过 F10.15（2 次） |

#### ui.ReaderLoadDeviceTest（2）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`ui.ReaderLoadDeviceTest#delayedSourceShowsFeedbackAndRetryStaysAboveOpenTools`](../app/src/androidTest/java/dev/picbranch/ui/ReaderLoadDeviceTest.java#L48) | 未执行 | 通过 C08.17（2 次） | 通过 F12.8 |
| [`ui.ReaderLoadDeviceTest#deletionMenuCannotOperateOnAnImageSelectedAfterOpening`](../app/src/androidTest/java/dev/picbranch/ui/ReaderLoadDeviceTest.java#L112) | 未执行 | 通过 C08.18（2 次） | 通过 F12.9 |

#### ui.ReaderNavigationTest（6）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`ui.ReaderNavigationTest#defaultZoomReopensWithItsSelectionAndSupportsCancelAndReset`](../app/src/androidTest/java/dev/picbranch/ui/ReaderNavigationTest.java#L151) | 通过 P07.1 | 未执行 | 通过 F18.1 |
| [`ui.ReaderNavigationTest#directFolderReadingKeepsItsRangeAndBookmarkAfterRecreation`](../app/src/androidTest/java/dev/picbranch/ui/ReaderNavigationTest.java#L203) | 通过 P07.5 | 未执行 | 未执行 |
| [`ui.ReaderNavigationTest#nextButtonRecordsAnAlreadyDecodedPageAfterSliding`](../app/src/androidTest/java/dev/picbranch/ui/ReaderNavigationTest.java#L233) | 通过 P07.4 | 未执行 | 未执行 |
| [`ui.ReaderNavigationTest#previousAndNextBothDrawAndHistoryCanExtendBackwards`](../app/src/androidTest/java/dev/picbranch/ui/ReaderNavigationTest.java#L256) | 通过 P07.3 | 未执行 | 未执行 |
| [`ui.ReaderNavigationTest#folderHistoryLoopAndTimedSequentialSlide`](../app/src/androidTest/java/dev/picbranch/ui/ReaderNavigationTest.java#L275) | 通过 P07.6 | 未执行 | 未执行 |
| [`ui.ReaderNavigationTest#continuousAxesCanRestBetweenImagesAndKeepTheBookmark`](../app/src/androidTest/java/dev/picbranch/ui/ReaderNavigationTest.java#L309) | 通过 P07.2 | 未执行 | 通过 F26.1（2 次） |

#### ui.ReaderPlaybackLifecycleTest（3）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`ui.ReaderPlaybackLifecycleTest#anOldHistoryLookupCannotOverrideASelectionThatReturnedToTheSamePhoto`](../app/src/androidTest/java/dev/picbranch/ui/ReaderPlaybackLifecycleTest.java#L46) | 未执行 | 未执行 | 未执行 |
| [`ui.ReaderPlaybackLifecycleTest#slideshowWaitsForTheChosenPhotoAndRestartsTheFullInterval`](../app/src/androidTest/java/dev/picbranch/ui/ReaderPlaybackLifecycleTest.java#L81) | 未执行 | 未执行 | 未执行 |
| [`ui.ReaderPlaybackLifecycleTest#resumingTheSameSystemReaderKeepsThePhotoZoomAndPan`](../app/src/androidTest/java/dev/picbranch/ui/ReaderPlaybackLifecycleTest.java#L120) | 未执行 | 未执行 | 未执行 |

#### ui.ReadingToolsTest（3）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`ui.ReadingToolsTest#fourTransformsAndSourceDimensions`](../app/src/androidTest/java/dev/picbranch/ui/ReadingToolsTest.java#L47) | 未执行 | 通过 C10.1（4 次） | 通过 F12.1（2 次） |
| [`ui.ReadingToolsTest#navigationKeepsCounterAndBothActionsAcrossLocales`](../app/src/androidTest/java/dev/picbranch/ui/ReadingToolsTest.java#L76) | 未执行 | 通过 C10.3（3 次） | 通过 F12.3 |
| [`ui.ReadingToolsTest#directOpenTapsStripSeekAndList`](../app/src/androidTest/java/dev/picbranch/ui/ReadingToolsTest.java#L140) | 未执行 | 通过 C10.2（4 次） | 通过 F12.2（2 次） |

#### ui.RenderDeviceTest（1）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`ui.RenderDeviceTest#backdropAlphaKernelGammaAndInitialAnchor`](../app/src/androidTest/java/dev/picbranch/ui/RenderDeviceTest.java#L28) | 未执行 | 通过 C02.2 | 通过 F10.14（2 次） |

#### ui.ReplacementCacheTest（1）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`ui.ReplacementCacheTest#deleteAndReplaceWithIdenticalMetadataLoadsNewPixels`](../app/src/androidTest/java/dev/picbranch/ui/ReplacementCacheTest.java#L25) | 通过 P01.9 | 通过 C07.45 | 通过 F10.9（2 次） |

#### ui.TabletWindowTest（1）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`ui.TabletWindowTest#wholeGalleryInExpandedWindow`](../app/src/androidTest/java/dev/picbranch/ui/TabletWindowTest.java#L39) | 未执行 | 未执行 | 未执行 |

#### ui.VideoControlsDeviceTest（1）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`ui.VideoControlsDeviceTest#failedVideoShowsOneReachableRetryAndKeepsSpeedAvailable`](../app/src/androidTest/java/dev/picbranch/ui/VideoControlsDeviceTest.java#L36) | 未执行 | 通过 C08.19（2 次） | 通过 F12.10 |

#### ui.ViewerOverlayTest（9）

| 源码与方法 | 前期旧构建 | 中间候选 | 最终轮 |
| --- | --- | --- | --- |
| [`ui.ViewerOverlayTest#viewerKeepsScreenOnByDefaultAndRespectsTheSavedSwitch`](../app/src/androidTest/java/dev/picbranch/ui/ViewerOverlayTest.java#L108) | 未执行 | 通过 C08.15（2 次） | 未执行 |
| [`ui.ViewerOverlayTest#singlePhotoBarsCastVisibleShadowsOntoThePhotoArea`](../app/src/androidTest/java/dev/picbranch/ui/ViewerOverlayTest.java#L158) | 未执行 | 通过 C08.11（2 次） | 未执行 |
| [`ui.ViewerOverlayTest#directOpenAndRotationLeavePhotoUnderBothOverlays`](../app/src/androidTest/java/dev/picbranch/ui/ViewerOverlayTest.java#L252) | 未执行 | 通过 C08.10（2 次） | 未执行 |
| [`ui.ViewerOverlayTest#globalTextEffectUpdatesOpenViewerWithoutMovingItsPhoto`](../app/src/androidTest/java/dev/picbranch/ui/ViewerOverlayTest.java#L280) | 未执行 | 通过 C08.16（2 次） | 未执行 |
| [`ui.ViewerOverlayTest#nativePhotoActionAndCollapseWorkWithTapGesturesDisabled`](../app/src/androidTest/java/dev/picbranch/ui/ViewerOverlayTest.java#L315) | 未执行 | 通过 C08.12（2 次） | 未执行 |
| [`ui.ViewerOverlayTest#gridSelectionAndBothContinuousAxesKeepRowsInPlace`](../app/src/androidTest/java/dev/picbranch/ui/ViewerOverlayTest.java#L349) | 未执行 | 通过 C08.13（2 次） | 未执行 |
| [`ui.ViewerOverlayTest#rotatingPhotoReflowsBothContinuousAxes`](../app/src/androidTest/java/dev/picbranch/ui/ViewerOverlayTest.java#L369) | 未执行 | 通过 C08.14（2 次） | 未执行 |
| [`ui.ViewerOverlayTest#explorerReusesExistingIndexAndBackFinishesReader`](../app/src/androidTest/java/dev/picbranch/ui/ViewerOverlayTest.java#L432) | 未执行 | 通过 C08.9（2 次） | 未执行 |
| [`ui.ViewerOverlayTest#confirmedLossOfExplorerSelectionReturnsToCallingFolder`](../app/src/androidTest/java/dev/picbranch/ui/ViewerOverlayTest.java#L446) | 未执行 | 通过 C08.8（2 次） | 未执行 |

### JVM 用例明细

`testDebugUnitTest` 共读取 19 份 XML，最后写入时间范围为 12-12 12:19:00 至 12-12 12:19:00。按 `testcase` 逐项检查失败、运行错误和跳过节点。

| 源码与方法 | JVM 结果 |
| --- | --- |
| [`BrowseSelectionTest#fullPhotoAccessSurvivesResumeUntilRevoked`](../app/src/test/java/dev/picbranch/BrowseSelectionTest.java#L31) | 通过 |
| [`BrowseSelectionTest#replacingPartialPhotoGrantInvalidatesSelectionEvenAtSameTier`](../app/src/test/java/dev/picbranch/BrowseSelectionTest.java#L20) | 通过 |
| [`BrowseSelectionTest#revokedFolderDropsOnlyItsAlbumAndItsOwnPhotos`](../app/src/test/java/dev/picbranch/BrowseSelectionTest.java#L8) | 通过 |
| [`BrowseSelectionTest#videoGrantChangesAffectAlbumsButNotPhotoOnlyFeeds`](../app/src/test/java/dev/picbranch/BrowseSelectionTest.java#L40) | 通过 |
| [`DisplayDatesTest#shortensOnlyUnquotedYearTokens`](../app/src/test/java/dev/picbranch/DisplayDatesTest.java#L7) | 通过 |
| [`GridThumbnailSpacingTest#everySpanCountKeepsConfiguredSeamsAndEdges`](../app/src/test/java/dev/picbranch/GridThumbnailSpacingTest.java#L8) | 通过 |
| [`HomeFieldOrderTest#defaultPlacesLongFieldsLastAndHidesLocation`](../app/src/test/java/dev/picbranch/HomeFieldOrderTest.java#L9) | 通过 |
| [`HomeFieldOrderTest#storedOrderKeepsKnownFieldsAndFillsInMissingFields`](../app/src/test/java/dev/picbranch/HomeFieldOrderTest.java#L16) | 通过 |
| [`SourceReaderPoolTest#missingOrUnreadableFileDoesNotRetireHealthySource`](../app/src/test/java/dev/picbranch/SourceReaderPoolTest.java#L91) | 通过 |
| [`SourceReaderPoolTest#refreshRejectsAConnectionThatStartedBeforeRetirementEvenWhenPoolWasEmpty`](../app/src/test/java/dev/picbranch/SourceReaderPoolTest.java#L105) | 通过 |
| [`SourceReaderPoolTest#removedImportCannotReuseAnOpenReaderAndOtherImportsStayConnected`](../app/src/test/java/dev/picbranch/SourceReaderPoolTest.java#L29) | 通过 |
| [`SourceReaderPoolTest#skipFailureOnPreviousSourceLeavesCurrentSourceOpen`](../app/src/test/java/dev/picbranch/SourceReaderPoolTest.java#L76) | 通过 |
| [`SourceReaderPoolTest#slowerDifferentSourceDoesNotReplaceTheNewerHealthySession`](../app/src/test/java/dev/picbranch/SourceReaderPoolTest.java#L142) | 通过 |
| [`SourceReaderPoolTest#transportFailureRetiresReaderBeforeFirstRetryButKeepsItsLeases`](../app/src/test/java/dev/picbranch/SourceReaderPoolTest.java#L52) | 通过 |
| [`ToneMatrixTest#grayscaleUsesLuminanceAndComposesWithNegative`](../app/src/test/java/dev/picbranch/ToneMatrixTest.java#L22) | 通过 |
| [`ToneMatrixTest#hueQuarterTurnFollowsRotationAndKeepsNeutralGray`](../app/src/test/java/dev/picbranch/ToneMatrixTest.java#L26) | 通过 |
| [`ToneMatrixTest#originalInverseAndBrightnessPreserveAlpha`](../app/src/test/java/dev/picbranch/ToneMatrixTest.java#L16) | 通过 |
| [`index.ImageWalkerTest#deepDirectoriesAreEnumeratedOnceAndCyclesAreIgnored`](../app/src/test/java/dev/picbranch/index/ImageWalkerTest.java#L56) | 通过 |
| [`index.ImageWalkerTest#extensionlessDocumentCanUseExactSupportedMime`](../app/src/test/java/dev/picbranch/index/ImageWalkerTest.java#L46) | 通过 |
| [`index.ImageWalkerTest#localMimeAndExtensionOnlyRemoteMatchForNamedFiles`](../app/src/test/java/dev/picbranch/index/ImageWalkerTest.java#L29) | 通过 |
| [`index.ParallelWalkerTest#boundedPrefetchDoesNotBufferAnEntireDirectoryAfterCancel`](../app/src/test/java/dev/picbranch/index/ParallelWalkerTest.java#L63) | 通过 |
| [`index.ParallelWalkerTest#incompleteSiblingKeepsAccessibleResultsAndTransportStopsTheBatch`](../app/src/test/java/dev/picbranch/index/ParallelWalkerTest.java#L77) | 通过 |
| [`index.ParallelWalkerTest#laterDirectoriesCanFinishFirstButPublishInOneThreadBfsOrder`](../app/src/test/java/dev/picbranch/index/ParallelWalkerTest.java#L29) | 通过 |
| [`render.BackdropBlurTest#matchesDirectFiveByFiveReferenceAndPreservesSource`](../app/src/test/java/dev/picbranch/render/BackdropBlurTest.java#L8) | 通过 |
| [`render.PixelKernelTest#cubicAndLanczosMatchReferenceReconstructionAtFractionalPositions`](../app/src/test/java/dev/picbranch/render/PixelKernelTest.java#L7) | 通过 |
| [`render.PixelKernelTest#gammaLightenAndSharpenHaveDifferentOutputs`](../app/src/test/java/dev/picbranch/render/PixelKernelTest.java#L37) | 通过 |
| [`render.PixelKernelTest#transparentNeighborsDoNotProduceBlackBorders`](../app/src/test/java/dev/picbranch/render/PixelKernelTest.java#L31) | 通过 |
| [`source.SafRootOverlapTest#exactVolumeAndDirectoryBoundariesProveEntireDeletedRoots`](../app/src/test/java/dev/picbranch/source/SafRootOverlapTest.java#L8) | 通过 |
| [`source.SmbDeleteResultTest#firstDeniedWriteKeepsTheOriginalError`](../app/src/test/java/dev/picbranch/source/SmbDeleteResultTest.java#L27) | 通过 |
| [`source.SmbDeleteResultTest#interruptedAfterOneWriteStopsAndReportsUncertainResult`](../app/src/test/java/dev/picbranch/source/SmbDeleteResultTest.java#L32) | 通过 |
| [`source.SmbDeleteResultTest#lostFirstReplyIsNotReportedAsAConfirmedRefusal`](../app/src/test/java/dev/picbranch/source/SmbDeleteResultTest.java#L42) | 通过 |
| [`source.SmbDeleteResultTest#singleFileDistinguishesOpenFailureFromLostWriteOrCloseResponse`](../app/src/test/java/dev/picbranch/source/SmbDeleteResultTest.java#L17) | 通过 |
| [`source.SmbDeleteResultTest#successfulPlanRunsExactlyOnceInChildFirstOrder`](../app/src/test/java/dev/picbranch/source/SmbDeleteResultTest.java#L52) | 通过 |
| [`source.SmbEndpointTest#roundTripDistinguishesPathsAndPreservesUnicode`](../app/src/test/java/dev/picbranch/source/SmbEndpointTest.java#L8) | 通过 |
| [`source.SmbIntegrationTest#manifestCancellationAndTransportLoss`](../app/src/test/java/dev/picbranch/source/SmbIntegrationTest.java#L82) | 通过 |
| [`source.SourceImportTest#failedSmbReplacementPreservesPreviousCiphertext`](../app/src/test/java/dev/picbranch/source/SourceImportTest.java#L81) | 通过 |
| [`source.SourceImportTest#failedTreeImportReleasesOnlyNewModesAndRestoresPriorRecords`](../app/src/test/java/dev/picbranch/source/SourceImportTest.java#L47) | 通过 |
| [`source.SourceImportTest#successfulImportKeepsTheGrantAndDistinguishesReplacement`](../app/src/test/java/dev/picbranch/source/SourceImportTest.java#L74) | 通过 |
| [`source.SourceImportTest#throwingCommitAlsoRollsBackAndPreservesTheOriginalError`](../app/src/test/java/dev/picbranch/source/SourceImportTest.java#L63) | 通过 |
| [`ui.PhotoRequestsTest#boundsFullDecodeOnTabletAndPanoramicViewport`](../app/src/test/java/dev/picbranch/ui/PhotoRequestsTest.java#L29) | 通过 |
| [`ui.PhotoRequestsTest#cacheKeysSeparateSourcesSameNamesAndUnknownTimestamps`](../app/src/test/java/dev/picbranch/ui/PhotoRequestsTest.java#L18) | 通过 |
| [`ui.ReaderLocatorTest#lookupFailureIsDistinctFromMissingAndCloseDiscardsPendingCallback`](../app/src/test/java/dev/picbranch/ui/ReaderLocatorTest.java#L26) | 通过 |
| [`ui.ReaderLocatorTest#onlyLatestRestoreAppliesAndExplorerSkipsUnusedGridLookup`](../app/src/test/java/dev/picbranch/ui/ReaderLocatorTest.java#L13) | 通过 |
| [`ui.ReaderLogicTest#goingBackFromTheStartExtendsHistoryAndCanBeRetraced`](../app/src/test/java/dev/picbranch/ui/ReaderLogicTest.java#L64) | 通过 |
| [`ui.ReaderLogicTest#manualJumpBranchesFromHistory`](../app/src/test/java/dev/picbranch/ui/ReaderLogicTest.java#L58) | 通过 |
| [`ui.ReaderLogicTest#randomDeckCoversEveryItemBeforeRepeatAndPreservesActualHistory`](../app/src/test/java/dev/picbranch/ui/ReaderLogicTest.java#L43) | 通过 |
| [`ui.ReaderLogicTest#tapDiagramsAndHitAreasUseTheSameBoundaries`](../app/src/test/java/dev/picbranch/ui/ReaderLogicTest.java#L10) | 通过 |
| [`ui.ReaderLogicTest#templatesRespectLiteralNamesAndAllVariables`](../app/src/test/java/dev/picbranch/ui/ReaderLogicTest.java#L35) | 通过 |
| [`ui.VideoPositionTest#completedVideoShowsTheEndButReopensAtTheBeginning`](../app/src/test/java/dev/picbranch/ui/VideoPositionTest.java#L44) | 通过 |
| [`ui.VideoPositionTest#failureDuringSeekRetainsTheMostRecentExplicitTarget`](../app/src/test/java/dev/picbranch/ui/VideoPositionTest.java#L18) | 通过 |
| [`ui.VideoPositionTest#olderSeekCompletionDoesNotCommitAStaleFrame`](../app/src/test/java/dev/picbranch/ui/VideoPositionTest.java#L32) | 通过 |
| [`ui.VideoPositionTest#retryUsesLatestObservedPlaybackPositionRatherThanTheInitialPosition`](../app/src/test/java/dev/picbranch/ui/VideoPositionTest.java#L7) | 通过 |
