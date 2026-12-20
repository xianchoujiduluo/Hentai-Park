## 中文

### 新功能

- Android 可在谷歌翻译和自定义翻译 API 之间切换，并设置接口地址、模型和密钥。
- Android 详情页可选择自动排列预览图，或固定每行显示 2 至 6 张。
- Android 点播播放器支持快进或快退 5 秒、还原画面缩放与旋转，以及查看视频编码和缓冲信息。

### 改进

- 添加站点时可查看分类、类型和简介。Android 可在当前页面勾选多个站点，再逐个确认安装。
- Apple 客户端恢复图文书架和站点网格，聚合搜索优先展示有作品预览的结果。
- Android 切换剧集时保留播放倍速，播放失败后仍可切换线路。
- 改进分段视频的播放和离线定位。无法合并为单个视频时，下载会保留可播放的本地清单和分片。
- 改进部分站点的图片加载，翻译为简体中文时会转换译文中残留的繁体字。

### 修复

- 修复 Android 部分站点登录时验证码无法加载的问题，系统 WebView 不支持站点隔离时会提示更新。
- 修复空编号规则干扰作品识别的问题，搜索时会按所选站点识别作品编号。
- 修复使用代理时本地 DNS 结果可能导致连接失败或域名分流规则失效的问题。

## English

### New

- On Android, switch between Google Translate and a custom translation API with your own endpoint, model and API key.
- Android detail pages can arrange previews automatically or show 2 to 6 images per row.
- The Android video player now lets you skip 5 seconds in either direction, reset zoom and rotation, and view codec and buffering details.

### Improvements

- Review each site's category, media type and description before adding it. On Android, select multiple sites on the current page and confirm each installation separately.
- Apple devices regain illustrated bookshelves and site grids. Cross-site search now shows results with previews first.
- Android keeps your playback speed between episodes and lets you switch streams after a playback error.
- Segmented videos play and seek more reliably offline. If segments cannot be combined into one video, downloads retain a playable local playlist and its segments.
- Images load more reliably on some sites. Simplified Chinese translations now convert remaining Traditional Chinese characters.

### Fixes

- Fixed missing login challenges on some Android sites. Android now prompts you to update WebView if it lacks site isolation support.
- Empty matching rules no longer interfere with work ID recognition. Search uses the rules of the selected sites.
- Fixed proxy connection failures and domain routing issues caused by local DNS responses.
