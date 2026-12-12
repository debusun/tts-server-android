// 微软 Edge 朗读（Read Aloud）在线语音插件，无需任何密钥。
//
// 微软自 2023 年起对朗读接口增加了 Sec-MS-GEC 令牌校验，令牌格式为
// "<CS64, 16 hex>-<SHA-256, 64 hex>"，缺失或格式不对会返回 HTTP 403。
// 令牌由 lib-tts 的 EdgeGec 计算（com.github.jing332.tts.speech.plugin.engine.util.EdgeGec），
// 必须放在连接 URL 的查询参数中，且 Sec-MS-GEC-Version 需以 "2-" 开头。
//
// 注意：微软朗读接口要求「文本语言」与「音色所属语言」一致，否则服务端不返回音频。

// 通过 java interop 访问 Kotlin 端实现的 GEC 令牌计算。
// 注意：这里必须用 var 而不是 const，否则会与全局的 EdgeGec 重复声明。
var EdgeGec = com.github.jing332.tts.speech.plugin.engine.util.EdgeGec;

// 内置语音包音色数据（来自 MultiTTS 语音包 microsoft_voice.zip）
const PACK_VOICES = {"zh-CN-XiaochenMultilingualNeural":["zh-CN","晓辰 多语言"],"zh-CN-XiaoxiaoMultilingualNeural":["zh-CN","晓晓 多语言"],"zh-CN-XiaoyuMultilingualNeural":["zh-CN","晓宇 多语言"],"zh-CN-YunfanMultilingualNeural":["zh-CN","云凡 多语言"],"zh-CN-YunxiaoMultilingualNeural":["zh-CN","云晓 多语言"],"zh-CN-YunyiMultilingualNeural":["zh-CN","云逸 多语言"],"zh-CN-YunxiaNeural":["zh-CN","男童-云夏"],"zh-CN-YunxiNeural":["zh-CN","男青年-云希🦄"],"zh-CN-YunfengNeural":["zh-CN","男中年-云枫"],"zh-CN-YunhaoNeural":["zh-CN","男中年-云皓"],"zh-CN-YunyeNeural":["zh-CN","男中年-云野🦄"],"zh-CN-XiaoyouNeural":["zh-CN","女童-晓悠"],"zh-CN-XiaoxiaoNeural":["zh-CN","女青年-晓晓🦄"],"zh-CN-XiaochenNeural":["zh-CN","女青年-晓辰"],"zh-CN-XiaomoNeural":["zh-CN","女中年-晓墨"],"zh-CN-XiaoqiuNeural":["zh-CN","女中年-晓秋"],"zh-CN-XiaoshuangNeural":["zh-CN","晓双"],"zh-CN-XiaoyiNeural":["zh-CN","晓伊"],"zh-CN-XiaohanNeural":["zh-CN","晓涵"],"zh-CN-XiaomengNeural":["zh-CN","晓梦"],"zh-CN-XiaoruiNeural":["zh-CN","晓睿"],"zh-CN-XiaoyanNeural":["zh-CN","晓颜"],"zh-CN-XiaozhenNeural":["zh-CN","晓甄"],"zh-CN-XiaorouNeural":["zh-CN","晓柔"],"zh-CN-YunyangNeural":["zh-CN","云扬"],"zh-CN-YunjianNeural":["zh-CN","云健"],"zh-CN-YunzeNeural":["zh-CN","云泽"],"zh-CN-YunjieNeural":["zh-CN","云杰"],"zh-CN-XiaoxiaoDialectsNeural":["zh-CN","晓晓 方言"],"zh-CN-XiaoxuanNeural":["zh-CN","晓萱"],"zh-CN-HuihuiRUS":["zh-CN","慧慧"],"zh-CN-Kangkang":["zh-CN","康康"],"zh-CN-Yaoyao":["zh-CN","瑶瑶"],"zh-CN-guangxi-YunqiNeural":["zh-CN","云奇 广西"],"zh-CN-henan-YundengNeural":["zh-CN","云登"],"zh-CN-liaoning-XiaobeiNeural":["zh-CN","晓北 辽宁"],"zh-CN-liaoning-YunbiaoNeural":["zh-CN","云彪 辽宁"],"zh-CN-shaanxi-XiaoniNeural":["zh-CN","晓妮"],"zh-CN-shandong-YunxiangNeural":["zh-CN","云翔"],"zh-CN-sichuan-YunxiNeural":["zh-CN","云希 四川"],"wuu-CN-XiaotongNeural":["wuu-CN","晓彤"],"wuu-CN-YunzheNeural":["wuu-CN","云哲"],"yue-CN-XiaoMinNeural":["yue-CN","晓敏"],"yue-CN-YunSongNeural":["yue-CN","云松"],"zh-HK-HiuMaanNeural":["zh-HK","曉曼"],"zh-HK-WanLungNeural":["zh-HK","雲龍"],"zh-HK-HiuGaaiNeural":["zh-HK","曉佳"],"zh-HK-Danny":["zh-HK","Danny"],"zh-HK-TracyRUS":["zh-HK","Tracy"],"zh-TW-HsiaoChenNeural":["zh-TW","曉臻"],"zh-TW-YunJheNeural":["zh-TW","雲哲"],"zh-TW-HsiaoYuNeural":["zh-TW","曉雨"],"zh-TW-HanHanRUS":["zh-TW","涵涵"],"zh-TW-Yating":["zh-TW","雅婷"],"zh-TW-Zhiwei":["zh-TW","志威"],"en-US-AnaNeural":["en-US","Ana"],"en-AU-CarlyNeural":["en-AU","Carly"],"en-GB-MaisieNeural":["en-GB","Maisie"],"en-AU-NatashaNeural":["en-AU","Natasha"],"en-AU-WilliamNeural":["en-AU","William"],"en-AU-AnnetteNeural":["en-AU","Annette"],"en-AU-DarrenNeural":["en-AU","Darren"],"en-AU-DuncanNeural":["en-AU","Duncan"],"en-AU-ElsieNeural":["en-AU","Elsie"],"en-AU-FreyaNeural":["en-AU","Freya"],"en-AU-JoanneNeural":["en-AU","Joanne"],"en-AU-KenNeural":["en-AU","Ken"],"en-AU-KimNeural":["en-AU","Kim"],"en-AU-NeilNeural":["en-AU","Neil"],"en-AU-TimNeural":["en-AU","Tim"],"en-AU-TinaNeural":["en-AU","Tina"],"en-AU-Catherine":["en-AU","Catherine"],"en-AU-HayleyRUS":["en-AU","Hayley"],"en-CA-ClaraNeural":["en-CA","Clara"],"en-CA-LiamNeural":["en-CA","Liam"],"en-CA-HeatherRUS":["en-CA","Heather"],"en-CA-Linda":["en-CA","Linda"],"en-GB-SoniaNeural":["en-GB","Sonia"],"en-GB-RyanNeural":["en-GB","Ryan"],"en-GB-LibbyNeural":["en-GB","Libby"],"en-GB-AbbiNeural":["en-GB","Abbi"],"en-GB-AlfieNeural":["en-GB","Alfie"],"en-GB-BellaNeural":["en-GB","Bella"],"en-GB-ElliotNeural":["en-GB","Elliot"],"en-GB-EthanNeural":["en-GB","Ethan"],"en-GB-HollieNeural":["en-GB","Hollie"],"en-GB-NoahNeural":["en-GB","Noah"],"en-GB-OliverNeural":["en-GB","Oliver"],"en-GB-OliviaNeural":["en-GB","Olivia"],"en-GB-ThomasNeural":["en-GB","Thomas"],"en-GB-MiaNeural":["en-GB","Mia"],"en-GB-George":["en-GB","George"],"en-GB-HazelRUS":["en-GB","Hazel"],"en-GB-Susan":["en-GB","Susan"],"en-HK-YanNeural":["en-HK","Yan"],"en-HK-SamNeural":["en-HK","Sam"],"en-IE-EmilyNeural":["en-IE","Emily"],"en-IE-ConnorNeural":["en-IE","Connor"],"en-IE-Sean":["en-IE","Sean"],"en-IN-NeerjaNeural":["en-IN","Neerja"],"en-IN-PrabhatNeural":["en-IN","Prabhat"],"en-IN-AashiNeural":["en-IN","Aashi"],"en-IN-AnanyaNeural":["en-IN","Ananya"],"en-IN-KavyaNeural":["en-IN","Kavya"],"en-IN-Heera":["en-IN","Heera"],"en-IN-PriyaRUS":["en-IN","Priya"],"en-IN-Ravi":["en-IN","Ravi"],"en-KE-AsiliaNeural":["en-KE","Asilia"],"en-KE-ChilembaNeural":["en-KE","Chilemba"],"en-NG-EzinneNeural":["en-NG","Ezinne"],"en-NG-AbeoNeural":["en-NG","Abeo"],"en-NZ-MollyNeural":["en-NZ","Molly"],"en-NZ-MitchellNeural":["en-NZ","Mitchell"],"en-PH-RosaNeural":["en-PH","Rosa"],"en-PH-JamesNeural":["en-PH","James"],"en-SG-LunaNeural":["en-SG","Luna"],"en-SG-WayneNeural":["en-SG","Wayne"],"en-TZ-ImaniNeural":["en-TZ","Imani"],"en-TZ-ElimuNeural":["en-TZ","Elimu"],"en-US-AvaMultilingualNeural":["en-US","Ava Multilingual"],"en-US-AndrewMultilingualNeural":["en-US","Andrew Multilingual"],"en-US-EmmaMultilingualNeural":["en-US","Emma Multilingual"],"en-US-BrianMultilingualNeural":["en-US","Brian Multilingual"],"en-US-AvaNeural":["en-US","Ava"],"en-US-AndrewNeural":["en-US","Andrew"],"en-US-EmmaNeural":["en-US","Emma"],"en-US-BrianNeural":["en-US","Brian"],"en-US-JennyNeural":["en-US","Jenny"],"en-US-GuyNeural":["en-US","Guy"],"en-US-AriaNeural":["en-US","Aria"],"en-US-DavisNeural":["en-US","Davis"],"en-US-JaneNeural":["en-US","Jane"],"en-US-JasonNeural":["en-US","Jason"],"en-US-SaraNeural":["en-US","Sara"],"en-US-TonyNeural":["en-US","Tony"],"en-US-NancyNeural":["en-US","Nancy"],"en-US-AmberNeural":["en-US","Amber"],"en-US-AshleyNeural":["en-US","Ashley"],"en-US-BrandonNeural":["en-US","Brandon"],"en-US-ChristopherNeural":["en-US","Christopher"],"en-US-CoraNeural":["en-US","Cora"],"en-US-ElizabethNeural":["en-US","Elizabeth"],"en-US-EricNeural":["en-US","Eric"],"en-US-JacobNeural":["en-US","Jacob"],"en-US-JennyMultilingualNeural":["en-US","Jenny Multilingual"],"en-US-MichelleNeural":["en-US","Michelle"],"en-US-MonicaNeural":["en-US","Monica"],"en-US-RogerNeural":["en-US","Roger"],"en-US-RyanMultilingualNeural":["en-US","Ryan Multilingual"],"en-US-SteffanNeural":["en-US","Steffan"],"en-US-AIGenerate1Neural":["en-US","AIGenerate1"],"en-US-AIGenerate2Neural":["en-US","AIGenerate2"],"en-US-BlueNeural":["en-US","Blue"],"en-US-AriaRUS":["en-US","Aria"],"en-US-BenjaminRUS":["en-US","Benjamin"],"en-US-GuyRUS":["en-US","Guy"],"en-US-ZiraRUS":["en-US","Zira"],"en-ZA-LeahNeural":["en-ZA","Leah"],"en-ZA-LukeNeural":["en-ZA","Luke"],"en-GB-AdaMultilingualNeural":["en-GB","Ada Multilingual"],"en-IN-AaravNeural":["en-IN","Aarav"],"en-IN-KunalNeural":["en-IN","Kunal"],"en-IN-RehaanNeural":["en-IN","Rehaan"],"af-ZA-AdriNeural":["af-ZA","Adri"],"af-ZA-WillemNeural":["af-ZA","Willem"],"am-ET-MekdesNeural":["am-ET","መቅደስ"],"am-ET-AmehaNeural":["am-ET","አምሀ"],"ar-AE-FatimaNeural":["ar-AE","فاطمة"],"ar-AE-HamdanNeural":["ar-AE","حمدان"],"ar-BH-LailaNeural":["ar-BH","ليلى"],"ar-BH-AliNeural":["ar-BH","علي"],"ar-DZ-AminaNeural":["ar-DZ","أمينة"],"ar-DZ-IsmaelNeural":["ar-DZ","إسماعيل"],"ar-EG-SalmaNeural":["ar-EG","سلمى"],"ar-EG-ShakirNeural":["ar-EG","شاكر"],"ar-EG-Hoda":["ar-EG","هدى"],"ar-IQ-RanaNeural":["ar-IQ","رنا"],"ar-IQ-BasselNeural":["ar-IQ","باسل"],"ar-JO-SanaNeural":["ar-JO","سناء"],"ar-JO-TaimNeural":["ar-JO","تيم"],"ar-KW-NouraNeural":["ar-KW","نورا"],"ar-KW-FahedNeural":["ar-KW","فهد"],"ar-LB-LaylaNeural":["ar-LB","ليلى"],"ar-LB-RamiNeural":["ar-LB","رامي"],"ar-LY-ImanNeural":["ar-LY","إيمان"],"ar-LY-OmarNeural":["ar-LY","أحمد"],"ar-MA-MounaNeural":["ar-MA","منى"],"ar-MA-JamalNeural":["ar-MA","جمال"],"ar-OM-AyshaNeural":["ar-OM","عائشة"],"ar-OM-AbdullahNeural":["ar-OM","عبدالله"],"ar-QA-AmalNeural":["ar-QA","أمل"],"ar-QA-MoazNeural":["ar-QA","معاذ"],"ar-SA-ZariyahNeural":["ar-SA","زارية"],"ar-SA-HamedNeural":["ar-SA","حامد"],"ar-SA-Naayf":["ar-SA","نايف"],"ar-SY-AmanyNeural":["ar-SY","أماني"],"ar-SY-LaithNeural":["ar-SY","ليث"],"ar-TN-ReemNeural":["ar-TN","ريم"],"ar-TN-HediNeural":["ar-TN","هادي"],"ar-YE-MaryamNeural":["ar-YE","مريم"],"ar-YE-SalehNeural":["ar-YE","صالح"],"az-AZ-BanuNeural":["az-AZ","Banu"],"az-AZ-BabekNeural":["az-AZ","Babək"],"bg-BG-KalinaNeural":["bg-BG","Калина"],"bg-BG-BorislavNeural":["bg-BG","Борислав"],"bg-BG-Ivan":["bg-BG","Иван"],"bn-BD-NabanitaNeural":["bn-BD","নবনীতা"],"bn-BD-PradeepNeural":["bn-BD","প্রদ্বীপ"],"bn-IN-TanishaaNeural":["bn-IN","তানিশা"],"bn-IN-BashkarNeural":["bn-IN","ভাস্কর"],"bs-BA-VesnaNeural":["bs-BA","Vesna"],"bs-BA-GoranNeural":["bs-BA","Goran"],"ca-ES-JoanaNeural":["ca-ES","Joana"],"ca-ES-EnricNeural":["ca-ES","Enric"],"ca-ES-AlbaNeural":["ca-ES","Alba"],"ca-ES-HerenaRUS":["ca-ES","Helena"],"cs-CZ-VlastaNeural":["cs-CZ","Vlasta"],"cs-CZ-AntoninNeural":["cs-CZ","Antonín"],"cs-CZ-Jakub":["cs-CZ","Jakub"],"cy-GB-NiaNeural":["cy-GB","Nia"],"cy-GB-AledNeural":["cy-GB","Aled"],"da-DK-ChristelNeural":["da-DK","Christel"],"da-DK-JeppeNeural":["da-DK","Jeppe"],"da-DK-HelleRUS":["da-DK","Helle"],"de-AT-IngridNeural":["de-AT","Ingrid"],"de-AT-JonasNeural":["de-AT","Jonas"],"de-AT-Michael":["de-AT","Michael"],"de-CH-LeniNeural":["de-CH","Leni"],"de-CH-JanNeural":["de-CH","Jan"],"de-CH-Karsten":["de-CH","Karsten"],"de-DE-KatjaNeural":["de-DE","Katja"],"de-DE-ConradNeural":["de-DE","Conrad"],"de-DE-AmalaNeural":["de-DE","Amala"],"de-DE-BerndNeural":["de-DE","Bernd"],"de-DE-ChristophNeural":["de-DE","Christoph"],"de-DE-ElkeNeural":["de-DE","Elke"],"de-DE-FlorianMultilingualNeural":["de-DE","Florian Mehrsprachig"],"de-DE-GiselaNeural":["de-DE","Gisela"],"de-DE-KasperNeural":["de-DE","Kasper"],"de-DE-KillianNeural":["de-DE","Killian"],"de-DE-KlarissaNeural":["de-DE","Klarissa"],"de-DE-KlausNeural":["de-DE","Klaus"],"de-DE-LouisaNeural":["de-DE","Louisa"],"de-DE-MajaNeural":["de-DE","Maja"],"de-DE-RalfNeural":["de-DE","Ralf"],"de-DE-SeraphinaMultilingualNeural":["de-DE","Seraphina Mehrsprachig"],"de-DE-TanjaNeural":["de-DE","Tanja"],"de-DE-HeddaRUS":["de-DE","Hedda"],"de-DE-Stefan":["de-DE","Stefan"],"el-GR-AthinaNeural":["el-GR","Αθηνά"],"el-GR-NestorasNeural":["el-GR","Νέστορας"],"el-GR-Stefanos":["el-GR","Στέφανος"],"es-AR-ElenaNeural":["es-AR","Elena"],"es-AR-TomasNeural":["es-AR","Tomas"],"es-BO-SofiaNeural":["es-BO","Sofia"],"es-BO-MarceloNeural":["es-BO","Marcelo"],"es-CL-CatalinaNeural":["es-CL","Catalina"],"es-CL-LorenzoNeural":["es-CL","Lorenzo"],"es-CO-SalomeNeural":["es-CO","Salome"],"es-CO-GonzaloNeural":["es-CO","Gonzalo"],"es-CR-MariaNeural":["es-CR","María"],"es-CR-JuanNeural":["es-CR","Juan"],"es-CU-BelkysNeural":["es-CU","Belkys"],"es-CU-ManuelNeural":["es-CU","Manuel"],"es-DO-RamonaNeural":["es-DO","Ramona"],"es-DO-EmilioNeural":["es-DO","Emilio"],"es-EC-AndreaNeural":["es-EC","Andrea"],"es-EC-LuisNeural":["es-EC","Luis"],"es-ES-ElviraNeural":["es-ES","Elvira"],"es-ES-AlvaroNeural":["es-ES","Álvaro"],"es-ES-AbrilNeural":["es-ES","Abril"],"es-ES-ArnauNeural":["es-ES","Arnau"],"es-ES-DarioNeural":["es-ES","Dario"],"es-ES-EliasNeural":["es-ES","Elias"],"es-ES-EstrellaNeural":["es-ES","Estrella"],"es-ES-IreneNeural":["es-ES","Irene"],"es-ES-LaiaNeural":["es-ES","Laia"],"es-ES-LiaNeural":["es-ES","Lia"],"es-ES-NilNeural":["es-ES","Nil"],"es-ES-SaulNeural":["es-ES","Saul"],"es-ES-TeoNeural":["es-ES","Teo"],"es-ES-TrianaNeural":["es-ES","Triana"],"es-ES-VeraNeural":["es-ES","Vera"],"es-ES-XimenaNeural":["es-ES","Ximena"],"es-ES-HelenaRUS":["es-ES","Helena"],"es-ES-Laura":["es-ES","Laura"],"es-ES-Pablo":["es-ES","Pablo"],"es-GQ-TeresaNeural":["es-GQ","Teresa"],"es-GQ-JavierNeural":["es-GQ","Javier"],"es-GT-MartaNeural":["es-GT","Marta"],"es-GT-AndresNeural":["es-GT","Andrés"],"es-HN-KarlaNeural":["es-HN","Karla"],"es-HN-CarlosNeural":["es-HN","Carlos"],"es-MX-DaliaNeural":["es-MX","Dalia"],"es-MX-JorgeNeural":["es-MX","Jorge"],"es-MX-BeatrizNeural":["es-MX","Beatriz"],"es-MX-CandelaNeural":["es-MX","Candela"],"es-MX-CarlotaNeural":["es-MX","Carlota"],"es-MX-CecilioNeural":["es-MX","Cecilio"],"es-MX-GerardoNeural":["es-MX","Gerardo"],"es-MX-LarissaNeural":["es-MX","Larissa"],"es-MX-LibertoNeural":["es-MX","Liberto"],"es-MX-LucianoNeural":["es-MX","Luciano"],"es-MX-MarinaNeural":["es-MX","Marina"],"es-MX-NuriaNeural":["es-MX","Nuria"],"es-MX-PelayoNeural":["es-MX","Pelayo"],"es-MX-RenataNeural":["es-MX","Renata"],"es-MX-YagoNeural":["es-MX","Yago"],"es-MX-HildaRUS":["es-MX","Hilda"],"es-MX-Raul":["es-MX","Raúl"],"es-NI-YolandaNeural":["es-NI","Yolanda"],"es-NI-FedericoNeural":["es-NI","Federico"],"es-PA-MargaritaNeural":["es-PA","Margarita"],"es-PA-RobertoNeural":["es-PA","Roberto"],"es-PE-CamilaNeural":["es-PE","Camila"],"es-PE-AlexNeural":["es-PE","Alex"],"es-PR-KarinaNeural":["es-PR","Karina"],"es-PR-VictorNeural":["es-PR","Víctor"],"es-PY-TaniaNeural":["es-PY","Tania"],"es-PY-MarioNeural":["es-PY","Mario"],"es-SV-LorenaNeural":["es-SV","Lorena"],"es-SV-RodrigoNeural":["es-SV","Rodrigo"],"es-US-PalomaNeural":["es-US","Paloma"],"es-US-AlonsoNeural":["es-US","Alonso"],"es-UY-ValentinaNeural":["es-UY","Valentina"],"es-UY-MateoNeural":["es-UY","Mateo"],"es-VE-PaolaNeural":["es-VE","Paola"],"es-VE-SebastianNeural":["es-VE","Sebastián"],"et-EE-AnuNeural":["et-EE","Anu"],"et-EE-KertNeural":["et-EE","Kert"],"eu-ES-AinhoaNeural":["eu-ES","Ainhoa"],"eu-ES-AnderNeural":["eu-ES","Ander"],"fa-IR-DilaraNeural":["fa-IR","دلارا"],"fa-IR-FaridNeural":["fa-IR","فرید"],"fi-FI-SelmaNeural":["fi-FI","Selma"],"fi-FI-HarriNeural":["fi-FI","Harri"],"fi-FI-NooraNeural":["fi-FI","Noora"],"fi-FI-HeidiRUS":["fi-FI","Heidi"],"fil-PH-BlessicaNeural":["fil-PH","Blessica"],"fil-PH-AngeloNeural":["fil-PH","Angelo"],"fr-BE-CharlineNeural":["fr-BE","Charline"],"fr-BE-GerardNeural":["fr-BE","Gerard"],"fr-CA-SylvieNeural":["fr-CA","Sylvie"],"fr-CA-JeanNeural":["fr-CA","Jean"],"fr-CA-AntoineNeural":["fr-CA","Antoine"],"fr-CA-ThierryNeural":["fr-CA","Thierry"],"fr-CA-Caroline":["fr-CA","Caroline"],"fr-CA-HarmonieRUS":["fr-CA","Harmonie"],"fr-CH-ArianeNeural":["fr-CH","Ariane"],"fr-CH-FabriceNeural":["fr-CH","Fabrice"],"fr-CH-Guillaume":["fr-CH","Guillaume"],"fr-FR-DeniseNeural":["fr-FR","Denise"],"fr-FR-HenriNeural":["fr-FR","Henri"],"fr-FR-AlainNeural":["fr-FR","Alain"],"fr-FR-BrigitteNeural":["fr-FR","Brigitte"],"fr-FR-CelesteNeural":["fr-FR","Celeste"],"fr-FR-ClaudeNeural":["fr-FR","Claude"],"fr-FR-CoralieNeural":["fr-FR","Coralie"],"fr-FR-EloiseNeural":["fr-FR","Eloise"],"fr-FR-JacquelineNeural":["fr-FR","Jacqueline"],"fr-FR-JeromeNeural":["fr-FR","Jerome"],"fr-FR-JosephineNeural":["fr-FR","Josephine"],"fr-FR-MauriceNeural":["fr-FR","Maurice"],"fr-FR-RemyMultilingualNeural":["fr-FR","Rémy Multilingue"],"fr-FR-VivienneMultilingualNeural":["fr-FR","Vivienne Multilingue"],"fr-FR-YvesNeural":["fr-FR","Yves"],"fr-FR-YvetteNeural":["fr-FR","Yvette"],"fr-FR-HortenseRUS":["fr-FR","Hortense"],"fr-FR-Julie":["fr-FR","Julie"],"fr-FR-Paul":["fr-FR","Paul"],"ga-IE-OrlaNeural":["ga-IE","Orla"],"ga-IE-ColmNeural":["ga-IE","Colm"],"gl-ES-SabelaNeural":["gl-ES","Sabela"],"gl-ES-RoiNeural":["gl-ES","Roi"],"gu-IN-DhwaniNeural":["gu-IN","ધ્વની"],"gu-IN-NiranjanNeural":["gu-IN","નિરંજન"],"he-IL-HilaNeural":["he-IL","הילה"],"he-IL-AvriNeural":["he-IL","אברי"],"he-IL-Asaf":["he-IL","אסף"],"hi-IN-SwaraNeural":["hi-IN","स्वरा"],"hi-IN-MadhurNeural":["hi-IN","मधुर"],"hi-IN-AaravNeural":["hi-IN","आरव"],"hi-IN-AnanyaNeural":["hi-IN","अनन्या"],"hi-IN-KavyaNeural":["hi-IN","काव्या"],"hi-IN-KunalNeural":["hi-IN","कुनाल"],"hi-IN-RehaanNeural":["hi-IN","रेहान"],"hi-IN-Hemant":["hi-IN","हेमन्त"],"hi-IN-Kalpana":["hi-IN","कल्पना"],"hr-HR-GabrijelaNeural":["hr-HR","Gabrijela"],"hr-HR-SreckoNeural":["hr-HR","Srećko"],"hr-HR-Matej":["hr-HR","Matej"],"hu-HU-NoemiNeural":["hu-HU","Noémi"],"hu-HU-TamasNeural":["hu-HU","Tamás"],"hu-HU-Szabolcs":["hu-HU","Szabolcs"],"hy-AM-AnahitNeural":["hy-AM","Անահիտ"],"hy-AM-HaykNeural":["hy-AM","Հայկ"],"id-ID-GadisNeural":["id-ID","Gadis"],"id-ID-ArdiNeural":["id-ID","Ardi"],"id-ID-Andika":["id-ID","Andika"],"is-IS-GudrunNeural":["is-IS","Guðrún"],"is-IS-GunnarNeural":["is-IS","Gunnar"],"it-IT-ElsaNeural":["it-IT","Elsa"],"it-IT-IsabellaNeural":["it-IT","Isabella"],"it-IT-DiegoNeural":["it-IT","Diego"],"it-IT-BenignoNeural":["it-IT","Benigno"],"it-IT-CalimeroNeural":["it-IT","Calimero"],"it-IT-CataldoNeural":["it-IT","Cataldo"],"it-IT-FabiolaNeural":["it-IT","Fabiola"],"it-IT-FiammaNeural":["it-IT","Fiamma"],"it-IT-GianniNeural":["it-IT","Gianni"],"it-IT-GiuseppeNeural":["it-IT","Giuseppe"],"it-IT-ImeldaNeural":["it-IT","Imelda"],"it-IT-IrmaNeural":["it-IT","Irma"],"it-IT-LisandroNeural":["it-IT","Lisandro"],"it-IT-PalmiraNeural":["it-IT","Palmira"],"it-IT-PierinaNeural":["it-IT","Pierina"],"it-IT-RinaldoNeural":["it-IT","Rinaldo"],"it-IT-Cosimo":["it-IT","Cosimo"],"it-IT-LuciaRUS":["it-IT","Lucia"],"ja-JP-NanamiNeural":["ja-JP","七海"],"ja-JP-KeitaNeural":["ja-JP","圭太"],"ja-JP-AoiNeural":["ja-JP","碧衣"],"ja-JP-DaichiNeural":["ja-JP","大智"],"ja-JP-MayuNeural":["ja-JP","真夕"],"ja-JP-NaokiNeural":["ja-JP","直紀"],"ja-JP-ShioriNeural":["ja-JP","志織"],"ja-JP-MasaruMultilingualNeural":["ja-JP","勝 多言語"],"ja-JP-Ayumi":["ja-JP","歩美"],"ja-JP-HarukaRUS":["ja-JP","春香"],"ja-JP-Ichiro":["ja-JP","一郎"],"jv-ID-SitiNeural":["jv-ID","Siti"],"jv-ID-DimasNeural":["jv-ID","Dimas"],"ka-GE-EkaNeural":["ka-GE","ეკა"],"ka-GE-GiorgiNeural":["ka-GE","გიორგი"],"kk-KZ-AigulNeural":["kk-KZ","Айгүл"],"kk-KZ-DauletNeural":["kk-KZ","Дәулет"],"km-KH-SreymomNeural":["km-KH","ស្រីមុំ"],"km-KH-PisethNeural":["km-KH","ពិសិដ្ឋ"],"kn-IN-SapnaNeural":["kn-IN","ಸಪ್ನಾ"],"kn-IN-GaganNeural":["kn-IN","ಗಗನ್"],"ko-KR-SunHiNeural":["ko-KR","선히"],"ko-KR-InJoonNeural":["ko-KR","인준"],"ko-KR-BongJinNeural":["ko-KR","봉진"],"ko-KR-GookMinNeural":["ko-KR","국민"],"ko-KR-HyunsuNeural":["ko-KR","현수"],"ko-KR-JiMinNeural":["ko-KR","지민"],"ko-KR-SeoHyeonNeural":["ko-KR","서현"],"ko-KR-SoonBokNeural":["ko-KR","순복"],"ko-KR-YuJinNeural":["ko-KR","유진"],"ko-KR-HeamiRUS":["ko-KR","해 미"],"lo-LA-KeomanyNeural":["lo-LA","ແກ້ວມະນີ"],"lo-LA-ChanthavongNeural":["lo-LA","ຈັນທະວົງ"],"lt-LT-OnaNeural":["lt-LT","Ona"],"lt-LT-LeonasNeural":["lt-LT","Leonas"],"lv-LV-EveritaNeural":["lv-LV","Everita"],"lv-LV-NilsNeural":["lv-LV","Nils"],"mk-MK-MarijaNeural":["mk-MK","Марија"],"mk-MK-AleksandarNeural":["mk-MK","Александар"],"ml-IN-SobhanaNeural":["ml-IN","ശോഭന"],"ml-IN-MidhunNeural":["ml-IN","മിഥുൻ"],"mn-MN-YesuiNeural":["mn-MN","Есүй"],"mn-MN-BataaNeural":["mn-MN","Батаа"],"mr-IN-AarohiNeural":["mr-IN","आरोही"],"mr-IN-ManoharNeural":["mr-IN","मनोहर"],"ms-MY-YasminNeural":["ms-MY","Yasmin"],"ms-MY-OsmanNeural":["ms-MY","Osman"],"ms-MY-Rizwan":["ms-MY","Rizwan"],"mt-MT-GraceNeural":["mt-MT","Grace"],"mt-MT-JosephNeural":["mt-MT","Joseph"],"my-MM-NilarNeural":["my-MM","နီလာ"],"my-MM-ThihaNeural":["my-MM","သီဟ"],"nb-NO-PernilleNeural":["nb-NO","Pernille"],"nb-NO-FinnNeural":["nb-NO","Finn"],"nb-NO-IselinNeural":["nb-NO","Iselin"],"nb-NO-HuldaRUS":["nb-NO","Hulda"],"ne-NP-HemkalaNeural":["ne-NP","हेमकला"],"ne-NP-SagarNeural":["ne-NP","सागर"],"nl-BE-DenaNeural":["nl-BE","Dena"],"nl-BE-ArnaudNeural":["nl-BE","Arnaud"],"nl-NL-FennaNeural":["nl-NL","Fenna"],"nl-NL-MaartenNeural":["nl-NL","Maarten"],"nl-NL-ColetteNeural":["nl-NL","Colette"],"nl-NL-HannaRUS":["nl-NL","Hanna"],"pl-PL-AgnieszkaNeural":["pl-PL","Agnieszka"],"pl-PL-MarekNeural":["pl-PL","Marek"],"pl-PL-ZofiaNeural":["pl-PL","Zofia"],"pl-PL-PaulinaRUS":["pl-PL","Paulina"],"ps-AF-LatifaNeural":["ps-AF","لطيفه"],"ps-AF-GulNawazNeural":["ps-AF","ګل نواز"],"pt-BR-FranciscaNeural":["pt-BR","Francisca"],"pt-BR-AntonioNeural":["pt-BR","Antônio"],"pt-BR-BrendaNeural":["pt-BR","Brenda"],"pt-BR-DonatoNeural":["pt-BR","Donato"],"pt-BR-ElzaNeural":["pt-BR","Elza"],"pt-BR-FabioNeural":["pt-BR","Fabio"],"pt-BR-GiovannaNeural":["pt-BR","Giovanna"],"pt-BR-HumbertoNeural":["pt-BR","Humberto"],"pt-BR-JulioNeural":["pt-BR","Julio"],"pt-BR-LeilaNeural":["pt-BR","Leila"],"pt-BR-LeticiaNeural":["pt-BR","Leticia"],"pt-BR-ManuelaNeural":["pt-BR","Manuela"],"pt-BR-NicolauNeural":["pt-BR","Nicolau"],"pt-BR-ThalitaMultilingualNeural":["pt-BR","Thalita multilíngue"],"pt-BR-ThalitaNeural":["pt-BR","Thalita"],"pt-BR-ValerioNeural":["pt-BR","Valerio"],"pt-BR-YaraNeural":["pt-BR","Yara"],"pt-BR-Daniel":["pt-BR","Daniel"],"pt-BR-HeloisaRUS":["pt-BR","Heloisa"],"pt-PT-RaquelNeural":["pt-PT","Raquel"],"pt-PT-DuarteNeural":["pt-PT","Duarte"],"pt-PT-FernandaNeural":["pt-PT","Fernanda"],"pt-PT-HeliaRUS":["pt-PT","Hélia"],"ro-RO-AlinaNeural":["ro-RO","Alina"],"ro-RO-EmilNeural":["ro-RO","Emil"],"ro-RO-Andrei":["ro-RO","Andrei"],"ru-RU-SvetlanaNeural":["ru-RU","Светлана"],"ru-RU-DmitryNeural":["ru-RU","Дмитрий"],"ru-RU-DariyaNeural":["ru-RU","Дария"],"ru-RU-EkaterinaRUS":["ru-RU","Екатерина"],"ru-RU-Irina":["ru-RU","Ирина"],"ru-RU-Pavel":["ru-RU","Павел"],"si-LK-ThiliniNeural":["si-LK","තිළිණි"],"si-LK-SameeraNeural":["si-LK","සමීර"],"sk-SK-ViktoriaNeural":["sk-SK","Viktória"],"sk-SK-LukasNeural":["sk-SK","Lukáš"],"sk-SK-Filip":["sk-SK","Filip"],"sl-SI-PetraNeural":["sl-SI","Petra"],"sl-SI-RokNeural":["sl-SI","Rok"],"sl-SI-Lado":["sl-SI","Lado"],"so-SO-UbaxNeural":["so-SO","Ubax"],"so-SO-MuuseNeural":["so-SO","Muuse"],"sq-AL-AnilaNeural":["sq-AL","Anila"],"sq-AL-IlirNeural":["sq-AL","Ilir"],"sr-Latn-RS-NicholasNeural":["sr-Latn","Nicholas"],"sr-Latn-RS-SophieNeural":["sr-Latn","Sophie"],"sr-RS-SophieNeural":["sr-RS","Софија"],"sr-RS-NicholasNeural":["sr-RS","Никола"],"su-ID-TutiNeural":["su-ID","Tuti"],"su-ID-JajangNeural":["su-ID","Jajang"],"sv-SE-SofieNeural":["sv-SE","Sofie"],"sv-SE-MattiasNeural":["sv-SE","Mattias"],"sv-SE-HilleviNeural":["sv-SE","Hillevi"],"sv-SE-HedvigRUS":["sv-SE","Hedvig"],"sw-KE-ZuriNeural":["sw-KE","Zuri"],"sw-KE-RafikiNeural":["sw-KE","Rafiki"],"sw-TZ-RehemaNeural":["sw-TZ","Rehema"],"sw-TZ-DaudiNeural":["sw-TZ","Daudi"],"ta-IN-PallaviNeural":["ta-IN","பல்லவி"],"ta-IN-ValluvarNeural":["ta-IN","வள்ளுவர்"],"ta-IN-Valluvar":["ta-IN","வள்ளுவர்"],"ta-LK-SaranyaNeural":["ta-LK","சரண்யா"],"ta-LK-KumarNeural":["ta-LK","குமார்"],"ta-MY-KaniNeural":["ta-MY","கனி"],"ta-MY-SuryaNeural":["ta-MY","சூர்யா"],"ta-SG-VenbaNeural":["ta-SG","வெண்பா"],"ta-SG-AnbuNeural":["ta-SG","அன்பு"],"te-IN-ShrutiNeural":["te-IN","శ్రుతి"],"te-IN-MohanNeural":["te-IN","మోహన్"],"te-IN-Chitra":["te-IN","చిత్ర"],"th-TH-PremwadeeNeural":["th-TH","เปรมวดี"],"th-TH-NiwatNeural":["th-TH","นิวัฒน์"],"th-TH-AcharaNeural":["th-TH","อัจฉรา"],"th-TH-Pattara":["th-TH","ภัทรา"],"tr-TR-EmelNeural":["tr-TR","Emel"],"tr-TR-AhmetNeural":["tr-TR","Ahmet"],"tr-TR-SedaRUS":["tr-TR","Seda"],"uk-UA-PolinaNeural":["uk-UA","Поліна"],"uk-UA-OstapNeural":["uk-UA","Остап"],"ur-IN-GulNeural":["ur-IN","گل"],"ur-IN-SalmanNeural":["ur-IN","سلمان"],"ur-PK-UzmaNeural":["ur-PK","عظمیٰ"],"ur-PK-AsadNeural":["ur-PK","اسد"],"uz-UZ-MadinaNeural":["uz-UZ","Madina"],"uz-UZ-SardorNeural":["uz-UZ","Sardor"],"vi-VN-HoaiMyNeural":["vi-VN","Hoài My"],"vi-VN-NamMinhNeural":["vi-VN","Nam Minh"],"vi-VN-An":["vi-VN","An"],"zu-ZA-ThandoNeural":["zu-ZA","Thando"],"zu-ZA-ThembaNeural":["zu-ZA","Themba"]};

const HOST = "speech.platform.bing.com";
const PATH = "/consumer/speech/synthesize/readaloud/edge/v1";
const TRUSTED_CLIENT_TOKEN = "6A5AA1D4EAFF4E9FB37E23D68491D6F4";
const VOICE_LIST_URL = "https://" + HOST + "/consumer/speech/synthesize/readaloud/voices/list?trustedclienttoken=" + TRUSTED_CLIENT_TOKEN;
const OUTPUT_FORMAT = "audio-24khz-48kbitrate-mono-mp3";
const SAMPLE_RATE = 24000;

// 线上列表未提供的语言/音色加此前缀：App 端据此标红并排在列表末尾
const MARK_UNAVAILABLE_PREFIX = "⛔ ";

let voices = [];

// ------------------------------------------------------------------ 工具函数

/** 无连字符的 UUID，与 edge-tts 的 connect_id() 一致。 */
function uuid() {
    // 先转成 JS 原生字符串，避免对 Java String 调用正则 replace 时产生重载歧义
    return ("" + java.util.UUID.randomUUID().toString()).split("-").join("");
}

/**
 * Edge 使用的时间戳格式（JavaScript 的 Date.toString 风格）：
 *   "Fri Dec 11 2026 17:14:53 GMT+0000 (Coordinated Universal Time)"
 *
 * 注意：必须是 UTC，且格式要与 edge-tts 一致，
 * 否则服务端只会返回 turn.start 而不返回音频。
 */
function edgeTimestamp() {
    let cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"));
    let days = ["Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"];
    let months = ["Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"];
    let pad = function (n) { return n < 10 ? "0" + n : "" + n; };
    return days[cal.get(java.util.Calendar.DAY_OF_WEEK) - 1] + " " +
        months[cal.get(java.util.Calendar.MONTH)] + " " +
        pad(cal.get(java.util.Calendar.DAY_OF_MONTH)) + " " +
        cal.get(java.util.Calendar.YEAR) + " " +
        pad(cal.get(java.util.Calendar.HOUR_OF_DAY)) + ":" +
        pad(cal.get(java.util.Calendar.MINUTE)) + ":" +
        pad(cal.get(java.util.Calendar.SECOND)) + " " +
        "GMT+0000 (Coordinated Universal Time)";
}

/**
 * XML 转义。
 *
 * 注意：这里不能用 text.replace(/&/g, ...)。
 * 传入的是 Java String，Rhino 会把它当作 Java 对象去匹配 String.replace 的重载，
 * 正则版本与 (char,char) 版本会产生「选择不明确」的歧义错误。
 * 因此统一先转成 JS 原生字符串再处理。
 */
function escapeXml(text) {
    let s = "" + text;
    s = s.split("&").join("&amp;");
    s = s.split("<").join("&lt;");
    s = s.split(">").join("&gt;");
    return s;
}

/** 服务端会拒绝部分控制字符。 */
function removeIncompatibleCharacters(text) {
    let s = "" + text;
    let out = "";
    for (let i = 0; i < s.length; i++) {
        let c = s.charCodeAt(i);
        // <=8, 11, 12, 14..31 替换为空格
        if (c <= 8 || c === 11 || c === 12 || (c >= 14 && c <= 31)) {
            out += " ";
        } else {
            out += s.charAt(i);
        }
    }
    return out;
}

function fullVoiceName(voice) {
    // "zh-CN-XiaoxiaoNeural" -> "Microsoft Server Speech Text to Speech Voice (zh-CN, Xiaoxiao)"
    // 注意：参数可能是 Java String，不能对其直接用正则（Rhino 会匹配到 Java 的
    // String.replace/exec 重载而产生歧义），因此先转成 JS 原生字符串。
    let v = "" + voice;
    let parts = v.split("-");
    if (parts.length < 3) return v;

    let lang = parts[0];
    let region = parts[1];
    let name = parts.slice(2).join("-");
    let idx = name.indexOf("-");
    if (idx >= 0) {
        region = region + "-" + name.substring(0, idx);
        name = name.substring(idx + 1);
    }
    return "Microsoft Server Speech Text to Speech Voice (" + lang + "-" + region + ", " + name + ")";
}

/**
 * 语速/音量：插件收到的是 0..100 的缩放值（50 为正常），
 * 转换为 SSML 的百分比偏移量（0 表示正常）。
 */
function toPercent(value) {
    let v = Number(value);
    if (v === null || v === undefined || isNaN(v)) v = 50;
    let pct = Math.round(v * 2 - 100);
    if (pct > 100) pct = 100;
    if (pct < -100) pct = -100;
    return (pct >= 0 ? "+" : "-") + Math.abs(pct) + "%";
}

/** 音高：0..100 缩放值转换为赫兹偏移。 */
function toPitch(value) {
    let v = Number(value);
    if (v === null || v === undefined || isNaN(v)) v = 50;
    let hz = Math.round((v - 50) / 10);
    return (hz >= 0 ? "+" : "-") + Math.abs(hz) + "Hz";
}

function buildSsml(text, voice, rate, volume, pitch) {
    // 先转成 JS 原生字符串再处理，避免 Rhino 匹配到 Java String 的重载
    let escaped = ("" + escapeXml(removeIncompatibleCharacters(text))).trim();
    return "<speak version='1.0' xmlns='http://www.w3.org/2001/10/synthesis' xml:lang='en-US'>" +
        "<voice name='" + fullVoiceName(voice) + "'>" +
        "<prosody pitch='" + pitch + "' rate='" + rate + "' volume='" + volume + "'>" +
        escaped +
        "</prosody></voice></speak>";
}

/**
 * 从一段文本中取出 "Key: value" 形式的字段值。
 *
 * 全部用纯 JS 字符串操作实现：传入的可能是 Java String，
 * 对其使用正则会在 Rhino 里触发 Java 方法重载的歧义。
 */
/** 去掉字符串首尾的空白（不使用正则，避免 Java String 的重载歧义）。 */
function trim(s) {
    let t = "" + s;
    let start = 0;
    let end = t.length;
    while (start < end && isSpace(t.charAt(start))) start++;
    while (end > start && isSpace(t.charAt(end - 1))) end--;
    return t.substring(start, end);
}

function isSpace(c) {
    return c === " " || c === "\t" || c === "\r" || c === "\n" || c === "\f" || c === "\v";
}

function headerValue(block, key) {
    let s = "" + block;
    let lines = s.split("\r\n");
    let lower = key.toLowerCase();
    for (let i = 0; i < lines.length; i++) {
        let line = lines[i];
        let colon = line.indexOf(":");
        if (colon < 0) continue;
        let name = trim(line.substring(0, colon)).toLowerCase();
        if (name === lower) {
            return trim(line.substring(colon + 1));
        }
    }
    return null;
}

/** 解析 WebSocket 文本消息头，取出 Path 字段。 */
function parsePath(message) {
    let s = "" + message;
    let idx = s.indexOf("\r\n\r\n");
    let block = idx >= 0 ? s.substring(0, idx) : s;
    let v = headerValue(block, "Path");
    return v === null ? "" : v;
}

/** 解析二进制音频帧：前 2 字节是头部长度，之后是头，其后是音频数据。 */
function parseAudioFrame(bytes) {
    if (bytes.length < 2) return null;
    let headerLength = ((bytes[0] & 0xFF) << 8) | (bytes[1] & 0xFF);
    if (2 + headerLength > bytes.length) return null;
    let header = "";
    for (let i = 2; i < 2 + headerLength; i++) {
        header += String.fromCharCode(bytes[i] & 0xFF);
    }
    let contentType = headerValue(header, "Content-Type");
    let path = headerValue(header, "Path");
    let audioStart = 2 + headerLength;
    let audioLength = bytes.length - audioStart;
    return {
        isAudio: path !== null && path === "audio",
        contentType: contentType,
        audioStart: audioStart,
        audioLength: audioLength
    };
}

/**
 * 把 Rhino 的各种二进制类型统一转成可按索引取值的数组。
 *
 * 注意：真实 WebSocket 回调给出的是 NativeBuffer（继承自 NativeUint8Array），
 * 它支持下标访问，但 length / byteLength 在 JS 侧都不可见。
 * 因此统一先包装成 Uint8Array（包装后 length 可见），再逐字节取出。
 */
function toByteArray(buf) {
    if (buf === null || buf === undefined) return null;

    let view = null;
    try {
        view = new Uint8Array(buf);
    } catch (e) {
        view = null;
    }

    if (view !== null && typeof view.length === "number" && view.length > 0) {
        let out = [];
        for (let i = 0; i < view.length; i++) out.push(view[i] & 0xFF);
        return out;
    }

    // 回退：本身就是可下标访问的数组
    if (typeof buf.length === "number" && buf.length >= 0) {
        let out = [];
        for (let i = 0; i < buf.length; i++) out.push(buf[i] & 0xFF);
        return out;
    }

    return null;
}

/**
 * 把字节数组包装成宿主可直接消费的 Uint8Array。
 *
 * 宿主的 JsBridgeInputStream.write() 接受 ByteArray / String /
 * NativeUint8Array / NativeArrayBuffer，其中 Uint8Array 最直接。
 */
function toUint8Array(arr) {
    let ab = new ArrayBuffer(arr.length);
    let view = new Uint8Array(ab);
    for (let i = 0; i < arr.length; i++) {
        view[i] = arr[i] & 0xFF;
    }
    return view;
}

// ------------------------------------------------------------------ 合成

let currentWs = null;

/**
 * 建立 WebSocket 连接并流式输出音频。
 *
 * 使用 getAudioV2 的 callback 模式：音频分片通过 callback.write() 推送，
 * 由宿主侧异步消费。这样才能配合 WebSocket 的异步回调。
 */
function synthesize(request, callback) {
    // request 是宿主传入的 java.util.Map，必须用 get() 取值；
    // 直接写 request.text 会得到 undefined（Map 不支持属性访问）。
    let text = request.get("text") || "";
    let voice = request.get("voice") || "";
    let speed = request.get("speed");
    if (speed === null || speed === undefined) speed = request.get("rate");
    let rate = toPercent(speed);
    let volume = toPercent(request.get("volume"));
    let pitch = toPitch(request.get("pitch"));

    let gotAudio = false;
    let done = false;

    let finish = function (errMsg) {
        if (done) return;
        done = true;
        if (currentWs !== null) {
            try { currentWs.cancel(); } catch (e) { }
            currentWs = null;
        }
        if (errMsg !== null) {
            callback.error(errMsg);
        } else {
            callback.close();
        }
    };

    let url = "wss://" + HOST + PATH +
        "?TrustedClientToken=" + TRUSTED_CLIENT_TOKEN +
        "&ConnectionId=" + uuid() +
        "&Sec-MS-GEC=" + EdgeGec.generate() +
        "&Sec-MS-GEC-Version=" + EdgeGec.VERSION;

    let ws = new Websocket(url, {
        "Pragma": "no-cache",
        "Cache-Control": "no-cache",
        "Origin": "chrome-extension://jdiccldimpdaibmpdkjnbmckianbfold",
        "User-Agent": EdgeGec.USER_AGENT,
        "Accept-Language": "en-US,en;q=0.9"
    });
    currentWs = ws;

    ws.on('open', function () {
        // 1. 发送音频配置
        let config = "X-Timestamp:" + edgeTimestamp() + "\r\n" +
            "Content-Type:application/json; charset=utf-8\r\n" +
            "Path:speech.config\r\n\r\n" +
            '{"context":{"synthesis":{"audio":{"metadataoptions":{' +
            '"sentenceBoundaryEnabled":"true","wordBoundaryEnabled":"false"' +
            '},"outputFormat":"' + OUTPUT_FORMAT + '"}}}}';
        ws.send(config);

        // 2. 发送 SSML 文本
        let ssml = "X-RequestId:" + uuid() + "\r\n" +
            "Content-Type:application/ssml+xml\r\n" +
            "X-Timestamp:" + edgeTimestamp() + "Z\r\n" +
            "Path:ssml\r\n\r\n" +
            buildSsml(text, voice, rate, volume, pitch);
        ws.send(ssml);
    });

    ws.on('binary', function (buf) {
        let bytes = toByteArray(buf);
        if (bytes === null) return;
        let frame = parseAudioFrame(bytes);
        if (frame === null || !frame.isAudio || frame.audioLength <= 0) return;
        gotAudio = true;
        callback.write(toUint8Array(bytes.slice(frame.audioStart, frame.audioStart + frame.audioLength)));
    });

    ws.on('text', function (msg) {
        if (parsePath(msg) === "turn.end") {
            if (gotAudio) {
                finish(null);
            } else {
                finish("未收到音频数据，请检查音色与文本语言是否匹配");
            }
        }
    });

    ws.on('error', function (err) {
        finish("Edge 朗读连接失败: " + err);
    });

    ws.on('close', function (code, reason) {
        if (done) return;
        if (gotAudio) {
            finish(null);
        } else if (code === 1007 || code === 1006) {
            finish("Edge 朗读连接被拒绝(code=" + code + ")，请检查音色与文本语言是否匹配");
        } else {
            finish("Edge 朗读连接关闭: " + code + " " + reason);
        }
    });
}

// ------------------------------------------------------------------ 插件定义

let PluginJS = {
    "name": "Edge",
    "id": "com.microsoft.edge.tts",
    "author": "TTS Server",
    "description": "微软 Edge 朗读在线语音，无需密钥",
    "iconUrl": "https://cn.bing.com/favicon.ico",
    "version": 1,
    "vars": {},

    "onStop": function () {
        if (currentWs !== null) {
            try { currentWs.cancel(); } catch (e) { }
            currentWs = null;
        }
    },

    "getAudioV2": function (request, callback) {
        synthesize(request, callback);
    },
};

// ------------------------------------------------------------------ 编辑器接口

/**
 * 合并线上音色列表与内置语音包音色。
 *
 * 线上列表反映服务端当前实际可用的音色；内置语音包收录了更完整的目录
 * （含中文名），其中部分音色可能服务端已下线，这里一并保留，
 * 选用时若服务端不支持会给出提示。
 */
function mergeVoices(online) {
    let result = [];
    let seen = {};
    for (let i = 0; i < online.length; i++) {
        let v = online[i];
        let code = v["ShortName"];
        if (!code || seen[code]) continue;
        seen[code] = true;
        let pack = PACK_VOICES[code];
        result.push({
            "ShortName": code,
            "Locale": v["Locale"] || (pack ? pack[0] : ""),
            "FriendlyName": pack ? pack[1] : (v["FriendlyName"] || ""),
            "Gender": v["Gender"],
            "Available": true
        });
    }
    // 追加内置语音包里线上未列出的音色
    for (let code in PACK_VOICES) {
        if (seen[code]) continue;
        let pack = PACK_VOICES[code];
        result.push({
            "ShortName": code,
            "Locale": pack[0],
            "FriendlyName": pack[1],
            "Gender": "",
            "Available": false
        });
    }
    return result;
}

let EditorJS = {
    "getAudioSampleRate": function () {
        return SAMPLE_RATE;
    },

    "isNeedDecode": function () {
        return true;
    },

    // 线上未提供的语言/音色统一加此前缀：App 端据此标红并排到列表末尾
    "getLocales": function () {
        let order = [];
        let hasAvailable = {};
        for (let i = 0; i < voices.length; i++) {
            let loc = voices[i]["Locale"];
            if (!loc) continue;
            if (order.indexOf(loc) < 0) {
                order.push(loc);
                hasAvailable[loc] = false;
            }
            if (voices[i]["Available"] !== false) hasAvailable[loc] = true;
        }
        let available = [], unavailable = [];
        for (let i = 0; i < order.length; i++) {
            let loc = order[i];
            if (hasAvailable[loc]) available.push(loc);
            else unavailable.push(MARK_UNAVAILABLE_PREFIX + loc);
        }
        available.sort();
        unavailable.sort();
        return available.concat(unavailable);
    },

    // 供系统 TTS 列表判断配置里的音色线上是否可用（true=线上提供）
    "getVoiceAvailability": function () {
        let result = {};
        for (let i = 0; i < voices.length; i++) {
            let v = voices[i];
            if (!v || !v["ShortName"]) continue;
            result[v["ShortName"]] = v["Available"] !== false;
        }
        return result;
    },

    "getVoices": function (locale) {
        let available = {};
        let unavailable = {};
        for (let i = 0; i < voices.length; i++) {
            let v = voices[i];
            if (locale && v["Locale"] !== locale) continue;
            let name = v["ShortName"];
            let label = v["FriendlyName"] ? v["ShortName"] + " (" + v["FriendlyName"] + ")" : v["ShortName"];
            if (v["Available"] === false) {
                unavailable[name] = MARK_UNAVAILABLE_PREFIX + label;
            } else {
                available[name] = label;
            }
        }
        // 线上未提供的音色排在末尾
        for (let name in unavailable) available[name] = unavailable[name];
        return available;
    },

    "onLoadData": function () {
        // 音色列表缓存到本地，避免每次联网拉取
        let jsonStr = "";
        if (ttsrv.fileExist('voices.json')) {
            jsonStr = ttsrv.readTxtFile('voices.json');
        } else {
            let resp = ttsrv.httpGet(VOICE_LIST_URL);
            if (resp.code() !== 200) {
                throw "获取音色列表失败: HTTP-" + resp.code();
            }
            jsonStr = resp.body().string();
            ttsrv.writeTxtFile('voices.json', jsonStr);
        }
        // 转成 JS 原生字符串再解析，避免 Rhino 的 Java String 包装影响
        voices = mergeVoices(JSON.parse("" + jsonStr));
    },

    "onLoadUI": function (ctx, linerLayout) {
    },

    "onVoiceChanged": function (locale, voice) {
    },
};
