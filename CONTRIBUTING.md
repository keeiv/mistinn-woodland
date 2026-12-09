<div align="center">

[EN](docs/CONTRIBUTING.en.md) | **繁中**

</div>

# 貢獻指南

歡迎錯誤修復、功能、測試、美術與文件更新。請 Fork 之後開 Pull Request；`main` 受保護，維護者自己的變更也一樣走 PR。

## 開工之前

- **先看 Issue。** 確認沒有人已經在做同一件事。有的話，在那個 Issue 留言協調。
- **錯誤先開 Issue**，寫下重現方式。**錯字**直接用 Issue 告訴我們，不用送 PR。
- 新增依賴、改變存檔格式、新增核心系統，或改變下面「這裡不做的事」，請先開 Issue 談。

## 先讀懂這座山谷

程式是照著世界寫的。有五條規則，所有玩法都從這裡長出來：

1. 霧會拿走字：先是東西的名字，再來是別人的，最後是自己的。
2. 鐘聲傳得到的地方，霧什麼都拿不走。
3. 從霧裡出來、沒有名字的人，森林會借一個名字給他，連同一個樣子。他們就是林客。
4. 借出去的字是從森林自己身上來的。字沒了，東西還在，只是沒有人說得出那是什麼。
5. 找到那樣東西、把它寫下來，字就還回去了。還得越多，鐘聲傳得越遠。

| 程式裡的詞 | 世界裡的意思 |
|---|---|
| valley / ledger | 山谷；記著發生過什麼的那本帳（山谷一本，每位玩家一本） |
| heart | 鐘心，玩家口袋裡那塊銅 |
| keeper | 鐘守。以前的那位，還有現在的你 |
| guest | 林客 |
| species / unnamed / naming | 叫得出或叫不出名字的東西；在書桌上寫下它 |
| zone / gate / reach | 山谷的一塊地方；打開下一塊需要的字數；鐘聲傳得到的範圍 |
| fog edge | 鐘聲的盡頭，走進去會繞回來 |
| rounds | 林客一天裡幾點在哪裡 |
| night tea / tale | 夜茶；火邊說的故事 |
| works | 大家一起蓋的橋、路燈與涼棚 |
| chestnuts | 栗子，這裡的錢 |
| chord | 八個音合在一起，鐘守聽得見的那段 |
| keepsafe | 讓山谷不會被弄壞、人不會受傷的規則 |

### 這裡不做的事

這個作品的樣子，有一半是由這些決定的。請不要加進來：

- **不傷人。** 沒有戰鬥、飢餓、死亡懲罰，也沒有嚇人的東西。
- **不催人。** 沒有限時活動、連續登入、過期的東西。離開多久都不會失去什麼，回來時也不會被責怪。
- **不拿錯過來逼人。** 看過的商品永遠買得到；過季的東西明年還在，夜茶也能提早請來。
- **不把人當數字。** 好感度不顯示數值，送禮不會被嫌棄。

新的台詞要接得上那位林客說話的樣子，三種語言都要寫。不要引用其他作品的角色、台詞、歌詞、名稱或設計。

## 使用 AI 工具

**AI 輔助寫程式是允許的。** 條件如下：

- **要標註。** 在 PR 說明的「AI 輔助」欄勾選有或沒有使用 AI。外部貢獻者的 PR 沒有勾選，CI 不會通過。
- **AI 不是共同作者。** CI 會檢查提交訊息裡每一位共同作者都是真人的 GitHub 帳號（請用 `ID+帳號@users.noreply.github.com`）。
- **責任在送出的人身上。** 不論用什麼工具寫，有安全隱患的 PR 在修好之前都不會合併。伺服器不信任客戶端：畫面只送出請求（`Ask`），所有檢查都在伺服器端完成。

## 開發環境

需要 JDK 25 與 Python 3；Gradle 由專案內的 wrapper 下載。

```powershell
.\build.ps1 build
```

原始碼放在同步資料夾或含中文的路徑時使用 `build.ps1`；其他路徑可以直接使用 `./gradlew build`。`.editorconfig` 與 `.vscode/` 已經照規範設定好。

## 程式碼與文字

寫法照霧宿旗下所有專案共用的 **[Mistinn Code Style](CODE_STYLE.md)**。這個專案自己的事：

- 伺服器邏輯放在 `src/main`，畫面放在 `src/client`。Mixin 只在找不到事件可用時使用，方法名以 `woodland$` 開頭。
- 玩家看得到的文字放在 `assets/woodland/lang`，`zh_tw.json`、`en_gb.json`、`ja_jp.json` 都要親手寫好，不接受直接機器翻譯的文字。
- 林客什麼時候會說哪句話，寫在 `data/woodland/talk.json`；一百零五樣東西的季節、時間與地點在 `data/woodland/species.json`。

## 美術

- **只收原創。** 不接受從其他遊戲、材質包或網路取得的貼圖、模型、音效與音樂。
- **AI 生成的圖像、音樂、音效與語音完全禁止。** 用腳本一筆一筆畫出來、合成出來的素材，由開發者與主創團隊依實際效果決定收不收。
- 畫風照原版：部件用自己最深的顏色描邊，光從左上方打，每種材質 4～5 個色階。配色是苔綠、銅綠、米白與燈籠的琥珀色。
- 林客是半動物、半植物或器物。新的林客要有自己的模型。
- 聲音一律 OGG，每個檔案都要記在 [CREDITS.md](CREDITS.md)。只提交成品，不放繪製用的原始檔。
- 開發者與主創團隊以外的美術要經過人工審查：CI 會擋下合併，直到團隊成員核准 PR 最新的提交。請附上遊戲裡的截圖。

## 測試

| 指令 | 內容 |
|---|---|
| `.\build.ps1 runGameTest` | 開一台專用伺服器，檢查山谷、林客與規則 |
| `.\build.ps1 runClientGameTest -PonlyTest=WoodlandSmokeTest` | 開遊戲，走進一座故事模式的新山谷 |
| `.\build.ps1 runClientGameTest -PonlyTest=WoodlandModesTest` | 兩個模式的差別，還有誰可以打開創造模式 |
| `.\build.ps1 runClientGameTest -PonlyTest=WoodlandStoryTest` | 把主線從掛上鐘心走到結局 |
| `.\build.ps1 runClientGameTest -PonlyTest=WoodlandTitleTest` | 主選單：每塊木牌都按得到、訪客簿記得住；也拍下每位林客與三種語言 |
| `.\build.ps1 runClientGameTest -PonlyTest=WoodlandPhotoTest` | 只拍照：每個畫面、三種語言、每個地方。改到畫面時請親眼看過 |

測試視窗預設隱藏且靜音，加上 `-Pvisible` 或 `-Ploud` 可以看見、聽見。照片存在 `build/run/clientGameTest/photos`。

加上 `-Pshaders` 時，Sodium 與 Iris 會照啟動器裝的版本一起載入；把光影包放進 `build/run/clientGameTest/shaderpacks`、在 `config/iris.properties` 打開後，`-PonlyTest=WoodlandShadeTest` 會在光影下拍山谷邊緣的霧、各個時辰、夜裡的燈與小島。專用伺服器的測試 `WoodlandServeTest` 要加 `-Peula`，表示你同意 [Minecraft EULA](https://aka.ms/MinecraftEULA)。

## 檢查

每個 PR 都要通過 Build、Server boot、Client boot、Art review、AI disclosure 與 Co-authors。`build` 會一併執行：

- **Checkstyle**（`config/checkstyle/checkstyle.xml`）：任何一條不符就失敗。
- **名稱**（`config/names/check_names.py`）：檔案與三份語系一致，鎖定清單 `locked.json` 裡的 id 與名字不能消失或改變。新增東西後執行 `python config/names/check_names.py --update`，把清單一起提交。
- **長度**（`config/sizes/check_sizes.py`）：Java 檔最多 600 行。

### 關於檢查訊息

CI 的訊息語氣有點乾。每一則都會指出檔案、錯在哪、該怎麼改；挖苦的對象永遠是那一行程式碼，不是寫它的人。覺得某則訊息說錯了或看不懂，請開 Issue。

## 提交與 Pull Request

提交訊息與 PR 標題使用 Conventional Commits 前綴（`feat:`、`fix:`、`docs:`、`style:`、`refactor:`、`test:`、`chore:`），搭配簡潔的繁體中文描述，例如 `feat: 夜茶可以點三種茶`。PR 說明照模板填寫。改變存檔格式時，寫明舊存檔怎麼辦。

## 發布

把 `gradle.properties` 的 `version` 改好、經 PR 合併，再推送相同版本的 tag `vX.Y.Z`。發布前會在同一個提交上重跑所有檢查，任何一項沒過就不發布。

## 授權

**AGPL-3.0-only**，作者 **Keeiv**。新貢獻採用相同授權，並保留貢獻者的著作權聲明。
