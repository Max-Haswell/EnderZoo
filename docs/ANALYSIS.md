# Ender Zoo (GTNH, 1.7.10) — технический анализ репозитория

Ветка: `arena/49177f8d-enderzoo`, база: `v1.4.0` (`8fe1997`).
Дата анализа: 2026-12-29.

---

## 0. Статус исправлений (обновлено)

Часть находок уже исправлена в ветке `arena/49177f8d-enderzoo`:

| Находка | Статус | Изменённые файлы |
|---|---|---|
| 4.1 Утечка и краш в `EntityDireWolf` | исправлено | `entity/EntityDireWolf.java` |
| 4.2 Нестабильные entity ID | частично: добавлен конфиг «Entity Ids», логирование назначенных ID и fallback при конфликте | `EnderZoo.java`, `entity/MobInfo.java`, `config/Config.java` |
| 4.3 Модификаторы сложности | частично: списки перенесены в поля экземпляра, очистка по `WorldEvent.Unload`, валидация значений. Значение по умолчанию `globalDifficultyModifierEnabled` **не менялось** | `spawn/MobSpawnEventHandler.java` |
| 4.4 `MobSpawns` | исправлено | `spawn/MobSpawns.java`, `spawn/MobSpawnEventHandler.java` |
| 4.5 OreDictionary `sand` | исправлено | `EnderZoo.java` |
| 4.6 Reflection в крипере | исправлено (кэш + защита от мгновенного взрыва) | `entity/EntityConcussionCreeper.java` |
| 4.7 `TeleportHelper` | исправлено (RNG мира, симметричное смещение по Y) | `entity/TeleportHelper.java` |
| 4.8 Ведьма: дубли и мёртвые ветки | исправлено | `entity/EntityWitherWitch.java` |
| 4.9 Конфиг в `final`-полях лука | исправлено | `item/ItemGuardiansBow.java` |
| 4.10 Мёртвый код и отладка | исправлено | `potion/*_WIP` удалены, `ClientProxy`, `EnderZoo`, `EntityPrimedCharge`, `RenderDirewolf`, `spawn/impl/AbstractBiomeFilter` |
| 4.11 Локализация GUI конфига | исправлено (en_US, ru_RU) | `lang/en_US.lang`, `lang/ru_RU.lang` |
| 4.12 Покрытие локалей | частично: добавлены `DireSlime`, иконка вкладки, имена секций; `tags.*` остаются только на английском | `lang/ru_RU.lang` |
| 4.13 `mcmod.info` | исправлено | `resources/mcmod.info` |
| 4.14 Мусорные текстуры | частично: удалён каталог `New folder`; `blockStructureMarker.png`/`itemStructureTool.png` оставлены | `resources/.../textures/blocks` |
| 4.17 `EntityEnderminy.NAME` | исправлено | `entity/EntityEnderminy.java` |
| 4.18 XXE в парсере XML | исправлено | `config/SpawnConfigParser.java` |
| 4.19 «Дырки» в WAILA-описаниях | исправлено | `waila/WailaCompat.java` |
| 4.15, 4.16, 4.20 (meta предмета, `setPosition`, валидация всего конфига) | не исправлено, требует отдельного решения | — |

Проверить сборкой в песочнице не удалось (нет JDK и доступа к GTNH Nexus) — синтаксис всех файлов
проверен парсером Java-грамматики, но `spotlessCheck`/компиляция должны быть прогнаны в CI.

### 0.1 Зависающие эффекты (по отчёту игрока: «отсчёт идёт, замирает на 00:09 и не заканчивается, пока не умрёшь»)

Механика 1.7.10 (сверено по исходникам `EntityLivingBase`, `PotionEffect`, `EntityPlayerMP`, `EntityArrow`):

* `EntityLivingBase.updatePotionEffects()` снимает истёкший эффект **только на сервере**
  (`if (!this.worldObj.isClient) { iterator.remove(); onFinishedPotionEffect(...); }`). Клиент ждёт пакет
  `S1EPacketRemoveEntityEffect`, который отправляет `EntityPlayerMP.onFinishedPotionEffect()`. Эффект, созданный
  на клиенте, серверу неизвестен ⇒ пакета не будет ⇒ иконка и таймер висят навсегда и пропадают только при
  смерти/респавне (создаётся новый `EntityPlayerSP`).
* `PotionEffect.combine()` при равном amplifier обновляет длительность только если новая больше, поэтому повторное
  наложение на каждом ударе/попадании стрелы «пришпиливает» таймер. При `Config.enchantmentWither{Duration} = 200`
  тиков HUD показывает `0:10` ровно один тик, а остальные 19 тиков из 20 — `0:09`, т.е. выглядит как «зависло на 00:09».
* `EntityArrow` вызывает `EnchantmentHelper.func_151385_b(shooter, target)` при попадании, т.е. зачарования
  EnderZoo работают и на стрелах (в том числе на стрелах мобов со случайно зачарованным луком).

| Место | Что было | Что сделано |
|---|---|---|
| `charge/BlockConfusingCharge.java` (`explodeEffect`, `@SideOnly(CLIENT)`) | confusion накладывался только на клиенте, сервер о нём не знал | наложение перенесено в `explode()` (сервер) с тем же расчётом длительности по расстоянию; на клиенте остались частицы и оверлей портала |
| `entity/EntityConcussionCreeper.java` (цикл по сущностям) | `setInstantConfusionOnPlayer` вызывался на обеих сторонах, клиентская копия эффекта не снималась | вызов только при `!worldObj.isRemote`; на клиенте — только звук и оверлей |
| `enchantment/EnchantmentWither{Arrow,Weapon}.java` | `addPotionEffect` на каждом ударе/попадании | эффект выдаётся, только если у цели его ещё нет (и только при `duration > 0`) |
| `CommonProxy`, `ClientProxy` | в `setInstantConfusionOnPlayer` смешаны серверная логика и клиентский визуал | разделено: `setInstantConfusionOnPlayer` (сервер) и `setPortalOverlayOnPlayer` (клиент, сравнение по `getEntityId()`) |

Не менялось: ванильные splash-зелья ведьмы (`EntityPotion`, `potion/BrewingUtil.java`) — длительность считает
`PotionHelper`, а обновление таймера при повторном попадании splash-зелья является ванильным поведением.

### 0.2 Вторая волна: проверка остального кода (v2.0.0)

| # | Проблема | Где | Как исправлено |
|---|---|---|---|
| 1 | Кулдаун атаки не работал: условие `ticksToNextAttack <= 20` истинно сразу после удара (`ticksToNextAttack = 20`), поэтому моб бил **каждый тик** — Dire Wolf наносил ×20 урона | `entity/ai/EntityAIAttackOnCollideAggressive.java` | условие заменено на `ticksToNextAttack <= 0`, кулдаун реально выдерживается |
| 2 | Тот же дефект у верхового Fallen Knight: `attackPause <= 20` | `entity/ai/EntityAIMountedAttackOnCollide.java` | `attackPause <= 0` |
| 3 | В NBT писалась длина фитиля как `byte` (значения > 127 переполняются) | `charge/EntityPrimedCharge.java` | пишется/читается как `int`, при отсутствии ключа берётся 80 |
| 4 | `readEntityFromNBT` проверял ключ `"charge"`, а `writeEntityToNBT` пишет `"chargeID"` — после перезагрузки чанка/мира заряд терял `charge` и **не взрывался никогда** | `charge/EntityPrimedCharge.java` | проверяется `"chargeID"`, заряд восстанавливается |
| 5 | Яйцо спавна: `EntityList.createEntityByName()` возвращает `null` для выключенного/незарегистрированного моба, результат кастовался в `EntityLiving` и падал NPE, при этом яйцо всё равно тратилось | `item/ItemSpawnEgg.java` | проверка `instanceof`, при неудаче `onItemUse` возвращает `false` и яйцо не тратится |
| 6 | Моб из яйца ставился через `setPosition` без поворота (всегда лицом на юг, в отличие от ванильного яйца) | `item/ItemSpawnEgg.java` | `setLocationAndAngles(..., rand*360, 0)`, есть защита от `null` |
| 7 | `GrowthMode.values()[byte]` без проверки: неизвестное значение из datawatcher/NBT → `ArrayIndexOutOfBoundsException` в тике сущности | `entity/EntityWitherCat.java` | ординал проверяется, при неверном значении возвращается `NONE` |
| 8 | `rand.nextInt(Config.direWolfPackHowlAmount ... + 1)` падал с `IllegalArgumentException` при отрицательном значении в конфиге | `entity/EntityDireWolf.java` | аргумент ограничен `Math.max(0, ...)` |
| 9 | То же для `witherWitchMaxCats` при спавне кошек | `entity/EntityWitherWitch.java` | ограничение `Math.max(0, ...)` |
| 10 | `IoUtil.getResourceAsStream()` возвращает `null` для отсутствующего ресурса → NPE без объяснения причины | `IoUtil.java` | выбрасывается `IOException` с именем ресурса, добавлена проверка в `readStream` |
| 11 | Неиспользуемый `EntityUtil.getDistanceSqToNearestPlayer()` возвращал `1` («игрок рядом»), когда игроков рядом нет | `entity/EntityUtil.java` | метод удалён как мёртвый код |
| 12 | Мелочи стиля: `;;`, `public static String NAME` вместо `final` | `entity/EntityFallenMount.java` | приведено к остальному коду |

Осталось неисправленным (требует решения по геймплею, а не багфикса): глобальный модификатор сложности включён по
умолчанию, звуки Wither Cat — ванильные кошачьи (`TODO` в коде), выбор эффекта зелья ведьмы зависит от порядка
`Potion.potionTypes`.

### 0.12 Двенадцатая волна: почему эффекты от мобов всё ещё висели (v12.0.0)

Отчёт: «эффекты, полученные от мобов, зависают на 9 секундах». В §0.1 для чар была закрыта только *повторная*
выдача эффекта (`isPotionActive`), но оставалась **клиентская** выдача: механика 1.7.10 (`EntityLivingBase.
updatePotionEffects`) снимает эффект **только на сервере**, поэтому клиентская копия остаётся в списке навсегда,
а её таймер либо замирает, либо «дёргается» обратно к полной длительности каждый раз, когда сервер присылает
`S1EPacketEntityEffect` (200 тиков ⇒ HUD показывает `0:10` один тик и `0:09` следующие 19 из 20 — ровно то, что
видит игрок).

| # | Проблема | Где | Как исправлено |
|---|---|---|---|
| 1 | Хуки чар `func_151368_a` (onEntityDamaged) выполнялись и **на клиенте**: моб-AI атакует на обеих сторонах, а `EntityArrow.onHit` вызывает `EnchantmentHelper.applyArthropodEnchantments(...)` вообще без проверки стороны, поэтому зачарованный меч/лук Fallen Knight выдавал игроку клиентскую копию wither на 200 тиков | `enchantment/EnchantmentWitherWeapon.java`, `enchantment/EnchantmentWitherArrow.java` | эффект выдаётся только при `!worldObj.isRemote`; проверка `isPotionActive` и `duration > 0` осталась |
| 2 | Защитная сетка: любой эффект, созданный на клиенте (этим или другим модом), остаётся в списке с истёкшим таймером, и HUD показывает его до смерти игрока | `ClientPotionEffectFix.java` (новый), регистрируется в `ClientProxy.load()` | на `ClientTickEvent` (END) у локального игрока удаляются эффекты с `getDuration() <= 0`; `removePotionEffect` на клиенте ничего не отправляет на сервер |

Проверено в этой волне (по исходникам 1.7.10, `leijurv/MineBot`, mcp918): `PotionEffect.onUpdate` уменьшает
длительность на обеих сторонах, но `updatePotionEffects` удаляет эффект только на сервере; `PotionEffect.combine`
поднимает длительность, если новая больше; `EntityPotion.onImpact` (splash-зелья ведьмы) закрыт `!isRemote`, т.е.
зелья ведьмы и тут не при чём; `EntityLivingBase.addPotionEffect` не отправляет пакетов на клиенте.
Также проверено по нашему коду, что после этой правки клиентских вызовов `addPotionEffect` в моде не осталось:
`CommonProxy`/`ClientProxy` вызываются только из серверных ветвей (`EntityConcussionCreeper`, `BlockConfusingCharge`).

### 0.11 Одиннадцатая волна: настройки заряда-контузии и клиентские вызовы (v11.0.0)

| # | Проблема | Где | Как исправлено |
|---|---|---|---|
| 1 | Телепортная часть **заряда-контузии** настраивалась параметрами **эндер-заряда**: `BlockConcussionCharge.explode` вызывал `BlockEnderCharge.doEntityTeleport(entity)`, который брал `Config.enderChargeRange` и `Config.enderChargeMaxTeleportRange`. То есть радиус и дальность телепорта контузии зависели от чужого заряда и менялись вместе с ним | `charge/BlockEnderCharge.java`, `charge/BlockConcussionCharge.java`, `config/Config.java` | у `doEntityTeleport` появилась перегрузка с явными параметрами; контузия использует собственные настройки `concussionChargeRange` (6) и `concussionChargeMaxTeleportRange` (64) — значения по умолчанию совпадают с прежним поведением |
| 2 | Визер-ведьма бросала зелья и на клиенте: ranged-AI выполняется на обеих сторонах, а `attackEntityWithRangedAttack`/`throwHealthPotion` не проверяли `worldObj.isRemote` — клиент мог создать несинхронизированную сущность зелья и мигание предмета в руке. Ванильная ведьма такие вызовы закрывает проверкой `!isRemote` | `entity/EntityWitherWitch.java` | в оба метода добавлен ранний выход при `worldObj.isRemote`; таймер атаки берётся у уже полученного `ItemStack`, а не повторным `getHeldItem()` |
| 3 | Четыре переопределения клиентских методов не имели `@SideOnly(Side.CLIENT)`, поэтому FML не вырезал их на выделенном сервере и класс сохранял ссылки на клиентские типы иконок: `BlockConfusingCharge.getIcon`, `ItemGuardiansBow.getIcon`, `ItemSpawnEgg.registerIcons`, `ItemSpawnEgg.getIconFromDamageForRenderPass` | перечисленные классы | аннотации добавлены, как в остальном коде |
| 4 | `WailaCompat.getWailaHead`/`getWailaTail` возвращали `null` вместо переданного списка, хотя контракт провайдера — вернуть (возможно неизменённый) список: любой вызывающий, который возьмёт результат, получил бы NPE | `waila/WailaCompat.java` | возвращается `currenttip` |

Проверено в этой волне и признаено корректным: конфиг (автоматическая сверка — мёртвых полей больше нет, все 136 полей читаются в коде),
`SpawnEntry`/`SpawnConfigParser` (группы: `min >= 0`, `max >= min`, иначе значения по умолчанию), `MobSpawns.addSpawn`/`remove`,
`EntityDireSlime` (порядок `setSlimeSize` → `super.readEntityFromNBT` не сбрасывает сохранённое здоровье, `SlimeConf` с защитой по размеру),
`EntityConcussionCreeper` (рефлексия по фитилю кэшируется, взрыв только на сервере, эффект ставится сервером),
`EntityEnderminy` (`findPlayerToAttack`, групповая агрессия, ограниченные циклы телепорта), `ItemGuardiansBow`
(расход стрел и урона на обеих сторонах как в ванили, FOV масштабирует значение, а не заменяет),
`EntityWitherWitch` (NBT котов, `manageCats`, `spawnCats` с `Math.max(0, …)`).

### 0.10 Десятая волна: трансформация визер-кота и мелочи конфига (v10.0.0)

| # | Проблема | Где | Как исправлено |
|---|---|---|---|
| 1 | При трансформации (и при обратном уменьшении) кот **лечился до полного здоровья** на каждом шаге: соотношение здоровья считалось **после** снятия модификатора максимального здоровья, поэтому раненый кот (15 из 30) выглядел как 15/12 = 125% базового максимума, результат умножался на новый максимум и обрезался до полного. Уменьшившийся кот при этом вообще не ограничивался новым максимумом и мог иметь здоровья больше, чем позволяет его максимум | `entity/EntityWitherCat.java` | соотношение считается **до** изменения модификатора; модификатор применяется только при росте; здоровье выставляется как `ratio * новый максимум` и `setHealth` обрезает его по максимуму |
| 2 | Максимальное здоровье трансформированного кота — это модификатор атрибута, который применял только сервер, а значение здоровья синхронизируется. Клиент показывал трансформированного кота с максимумом 12 при здоровье 30 (в WAILA и подобных оверлеях). | `entity/EntityWitherCat.java` | клиент применяет тот же модификатор при смене масштаба (`updateMaxHealthModifier`), значение здоровья при этом не трогается — оно приходит с сервера |
| 3 | `witherCatAngryHealth` и `witherCatAngryAttackDamage` использовались в логике, но **не читались из конфига**: параметры трансформированного кота нельзя было настроить, в отличие от остальных его характеристик | `config/Config.java` | оба параметра стали обычными настройками секции `witherCat` с описаниями (появляются и в конфиг-файле, и в GUI) |
| 4 | Поджиг соседнего заряда: `world.rand.nextInt(entity.getFuse() / 4)` при фитиле короче 4 тиков даёт границу 0 и `IllegalArgumentException` в тике блока | `charge/BlockConfusingCharge.java` | нижняя граница `Math.max(1, ...)` |
| 5 | Ошибки конфигурации (`Config`, `SpawnConfig`, `SpawnConfigParser`) печатались через `e.printStackTrace()` в stderr рядом с сообщением в лог | `config/*` | сообщение и исключение пишутся одним вызовом `Log.error(...)` |
| 6 | Мёртвый закомментированный отладочный код в `EntityDireWolf` (печать в `System.out`, неиспользуемый `isCreatureType`, `nextprinttime`) | `entity/EntityDireWolf.java` | удалён |

Проверено в этой волне и признано корректным: симметрия NBT-ключей во всех `readEntityFromNBT`/`writeEntityToNBT` (автоматическая сверка, расхождений нет), клиент-серверное разделение (все классы с `net.minecraft.client.*` создаются только из `ClientProxy`/рендеров; `@Mod(guiFactory=...)` читается только клиентом), отсутствие CME при обходе AI-задач и списков мобов, `EntityUtil`/`SpawnUtil` (все циклы ограничены, `getBlock` за границами мира возвращает воздух),
события `sounds.json` (`direwolf.death/growl/howl/hurt`) совпадают с константами моба, статическое состояние `packHowl`/`lastHowl` в `EntityDireWolf` (общая «волчья волна» — задумано, используется только для выбора звука), расчёты `EntityAIRangedAttack`/`EntityAIMountedArrowAttack` (деление на `attackRange`, значения не нулевые), `EntityFallenKnight.getRandomEquipmentLevel`/`getSwordForLevel` (границы `nextInt` корректны), `EntityPrimedCharge` (фитиль уменьшается один раз, `super.onUpdate` не нужен, как в `EntityTNTPrimed`).

### 0.9 Девятая волна: порядок регистрации чар и имя артефакта (v9.0.0)

| # | Проблема | Где | Как исправлено |
|---|---|---|---|
| 1 | В логе при старте: `Could not find enchantment with name enchantment.enderzoo.witherArrow when parsing enchanter recipes` (и то же для `witherWeapon`). Ender IO ищет чары по имени, перебирая `Enchantment.enchantmentsList` (`EnchanterRecipe.getEnchantmentFromName`), и делает это в **своём** `postInit` (`EnderIO.postInit` → `EnchanterRecipeManager.loadRecipesFromConfig()`). Мы регистрировали чары в своём `postInit`, а порядок `postInit` у модов не гарантирован (EnderIO идёт раньше), поэтому в момент разбора рецептов чар мода ещё не существовало — рецепты энчантера для `witheringDust`/зелий молча отбрасывались | `EnderZoo.java` | чары регистрируются в `preInit` сразу после `Config.load(...)`, до всех `init`/`postInit` других модов; `Enchantments.getInstance()` идемпотентен, вызов из `postInit` убран |

В той же волне приведено в порядок имя артефакта: `addon.gradle` подставлял в `archiveVersion` major-компонент
версии (`9` → `Ender.Zoo-9.jar`), хотя тег называется `v9`. Теперь в `archiveVersion` идёт сам тег (`v9`), поэтому
файл называется `Ender.Zoo-v9.jar` и совпадает с тегом и заголовком релиза; версия внутри jar остаётся `9.0.0`.

Две другие строки из того же лога к моду отношения не имеют: `EnchanterRecipes_Core.xml` в Ender IO содержит рецепты для
необязательных модов, и предупреждения по `enchantment.repair` и `enchantment.soul_stealer` (мод `SSTOW`, Soul Shards:
The Old Ways) означают, что соответствующего мода в сборке нет либо он тоже регистрирует чары позже.

Проверено в этой волне: `EnchanterRecipe.getEnchantmentFromName` (перебор `enchantmentsList` по `getName()` — наш
`setName("enderzoo.witherArrow")` даёт ровно `enchantment.enderzoo.witherArrow`), порядок вызовов в `EnderIO.preInit`/
`postInit`, содержимое `EnchanterRecipes_Core.xml` (наши чары там есть: `witheringDust` и два зелья), а также то, что
перенос регистрации в `preInit` не конфликтует с `Enchantment.addToBookList` из v8.0.0.

### 0.8 Восьмая волна: чары и фильтры биомов (v8.0.0)

| # | Проблема | Где | Как исправлено |
|---|---|---|---|
| 1 | Оба чара (`Withering`/`Decay`) регистрировались, но не добавлялись в `Enchantment.enchantmentsBookList`. Стол зачарования и все остальные источники случайных чар (`EnchantmentHelper.buildEnchantmentList` → `mapEnchantmentData` → `enchantmentsBookList`) берут кандидатов именно из этого списка, который ваниль заполняет один раз своими чарами. Итог: в выживании чары мода получить было нельзя (Forge специально добавляет `Enchantment.addToBookList` для модов) | `enchantment/Enchantments.java` | после создания чара вызывается `Enchantment.addToBookList(...)`; ошибка не роняет игру, а пишется в лог |
| 2 | Фильтр биомов, в котором объявлены **только исключения** (например «любой биом, кроме NETHER»), матчил пустой массив биомов: `getMatchedBiomes()` возвращал пустоту, потому что положительных записей нет. Запись спавна при этом молча не работала, хотя `isMatchingBiome` для такого фильтра считал подходящими все неисключённые биомы | `spawn/impl/AbstractBiomeFilter.java`, `BiomeFilterAny`, `BiomeFilterAll` | пустой массив возвращается только если в фильтре нет вообще никаких записей (`hasNoDescriptors`); фильтр только с исключениями теперь матчит все неисключённые биомы, как и обещает `isMatchingBiome` |

Проверено в этой волне и признано корректным: `Config` (автоматическая сверка: ни один ключ не читается дважды,
значения по умолчанию в `get(...)` и в `getInt/getDouble(...)` совпадают во всех настройках), локализация (все 14
секций конфига, все `item.*`/`entity.*` ключи и `enchantment.enderzoo.*` присутствуют в `en_US.lang`), рефлексия в
`ItemWitheringDust` (`PotionHelper.field_77927_l` сверено с официальными MCP-мэппингами 1.7.10), `BrewingUtil`,
прокси (`CommonProxy`/`ClientProxy`, `setPortalOverlayOnPlayer` сравнивает игроков по entity id), `ItemSpawnEgg`
(яйцо не тратится, если моб отключён), `SpawnConfig`/`SpawnConfigParser`, `EnchantmentWither*` (эффект накладывается
только если его ещё нет — иначе таймер «залипал»), `EntityWitherCat` (границы `growthMode`). Дополнительно сверено с
upstream `GTNewHorizons/EnderZoo`: в нашей ветке накопленные исправления новее (upstream всё ещё содержит
`nextInt(1)+1`, конфиг в enum-ах, отсутствие проверки `fuseTime > 0` и т. п.).

### 0.7 Седьмая волна: мёртвые настройки конфига (v7.0.0)

| # | Проблема | Где | Как исправлено |
|---|---|---|---|
| 1 | `direWolfHardAttackModifier` («The increase to damage when playing on hard») читался из конфига, но нигде не использовался: прямой волк бил одинаково на всех сложностях. Единственная реализация «хард-бонуса» была у Wither Cat | `entity/EntityDireWolf.java` | при инициализации атрибутов на сложности Hard базовый урон увеличивается на значение настройки (по аналогии с `witherCatAngryAttackDamageHardModifier`) |
| 2 | `enderminyMaxGroupSize` («Maximum number of Enderminies that will spawn in a single group») не читался нигде: размер группы эндермини задаётся записью спавна в `SpawnConfig_Core.xml` (`minGrp`/`maxGrp`) | `config/Config.java` | мёртвая настройка удалена, чтобы конфиг не обещал несуществующего поведения |
| 3 | `mcmod.info` в поле `url` вёл на upstream-репозиторий GTNewHorizons | `src/main/resources/mcmod.info` | ссылка заменена на репозиторий этой сборки |

Проверено в этой волне дополнительно: `EntityConcussionCreeper` (взрыв через рефлексию полей ванильного крипера, эффекты
только на сервере, дроп), `EntityFallenMount` (маунт, броня, деспавн в мирном режиме, `updateAttackAI`),
`RenderFallenMount`, `RenderDirewolf`, `GuardiansBowRenderer`, `PacketExplodeEffect`, `EntityPrimedCharge`
(NBT позиции пишет `Entity.writeToNBT` — `writeEntityToNBT` абстрактный, поэтому отсутствие `super` не баг),
`EntityWitherWitch`/`EntityWitherCat` (рост, лечение, возврат здоровья после роста), `MobSpawnEventHandler`,
`MobSpawns` (remove/add spawn, фильтры биомов), `GuiConfigFactoryEnderZoo` + сверка с FML: имена категорий в GUI
совпадают с ключами конфига (`getCategory` приводит к нижнему регистру), `TeleportHelper`, `ConfigFactoryEnderZoo`,
`ItemSpawnEgg`. Дополнительно автоматически проверено: во всех сущностях переопределения `onUpdate`/`onLivingUpdate`/
`onDeath`/`setDead`/`read`/`writeEntityFromNBT` вызывают `super` (кроме намеренных исключений), текстуры мобов лежат в
`assets/enderzoo/entity/`, format-строк в `lang`-файлах нет.

### 0.6 Шестая волна: клиентский код, конфиг и рендер (v6.0.0)

| # | Проблема | Где | Как исправлено |
|---|---|---|---|
| 1 | `spawnParticles()` в сущности Wither Cat использует `Minecraft.getMinecraft()` и `EntityFX`, но не помечен `@SideOnly(Side.CLIENT)`. На выделенном сервере клиентских классов нет, а FML вырезает только помеченные методы, поэтому класс сущности держит ссылки на отсутствующие типы — классический `NoClassDefFoundError` на сервере | `entity/EntityWitherCat.java` | метод помечен `@SideOnly(Side.CLIENT)`; вызов остаётся под `if (worldObj.isRemote)`, как требует стандартный приём Forge |
| 2 | `ATTACK_MOVE_SPEED` — `static final` копия `Config.fallenKnightChargeSpeed`, снятая при инициализации класса: изменение `fallenKnightChargeSpeed` в GUI не применялось до перезапуска (остальной мод читает конфиг «на лету») | `entity/EntityFallenKnight.java` | константа удалена, скорость читается из конфига при создании AI |
| 3 | То же для `MOUNTED_ATTACK_MOVE_SPEED` (`fallenMountChargeSpeed`), причём это публичная константа, которую использовал ещё и рыцарь | `entity/EntityFallenMount.java` | константа заменена методом `getMountedAttackMoveSpeed()`, читающим конфиг |
| 4 | `PATH`/`ResourceLocation` в рендерерах Concussion Creeper и Enderminy вычислялись один раз при загрузке класса: переключатель «старая текстура» в GUI не работал без перезапуска | `entity/render/RenderConcussionCreeper.java`, `entity/render/RenderEnderminy.java` | текстура выбирается при отрисовке и кэшируется до изменения настройки |

Проверено в этой волне дополнительно и признано корректным: `Config` (все поля загружаются из конфига, категории
создаются до чтения), подписка `Config.onConfigChanged` на `FMLCommonHandler.instance().bus()` — сверено с исходником
FML 1.7.10, где `GuiConfig` постит `OnConfigChangedEvent` именно в эту шину; симметрия NBT-ключей во всех сущностях
(`scale`/`growthMode`/`canBreakDoors`/`cats`/`chargeID`); `SpawnConfigParser` (защита от NPE на битых записях,
`BASE_LAND_TYPES`, неизвестный тип биома даёт предупреждение); имена мобов в `SpawnConfig_Core.xml` совпадают с
`NAME` из кода; `ItemGuardiansBow` (натяжение, чары, расход стрел, FOV); `EntityWitherWitch` (кошки, дроп,
броски зелий); `EntityAIAttackOnCollideAggressive`, `EntityAIMountedAttackOnCollide`,
`EntityAINearestAttackableTargetBounded`, `EntityAIFollowOwner`, `EntityAIAttackOnCollideOwned`,
`EntityUtil`, `VecUtil`, `IoUtil`, `Log`.

### 0.5 Пятая волна: datawatcher и ranged AI (v5.0.0)

| # | Проблема | Где | Как исправлено |
|---|---|---|---|
| 1 | `EntityPrimedCharge` занимал в datawatcher **индекс 2**, который в ванильном `Entity` — строка имени (`0` флаги, `1` воздух, `2` имя, `3` видимость имени, `4` тишина). `Entity.writeToNBT` всегда читает имя (`getWatchableObjectString(2)`), поэтому сохранение чанка с активным зарядом падало с `ClassCastException`, а `AnvilChunkLoader` глотает исключение и чанк **не сохраняется** (тихая потеря данных). Плюс ломалось любое чтение/установка имени такого entity | `charge/EntityPrimedCharge.java` | id заряда перенесён на свободный индекс `20` (значение не сериализуется, в NBT свой ключ, ломать сейвы нечем) |
| 2 | В ranged AI ведьмы счётчик `timeTargetHidden` никогда не увеличивался, поэтому условие «перестать преследовать невидимую цель через 100 тиков» было мёртвым — моб гнался за целью за стеной бесконечно | `entity/ai/EntityAIRangedAttack.java` | счётчик увеличивается, пока цель не видна, и сбрасывается при появлении цели в поле зрения (и в `resetTask`) |

Проверено в этой волне и признано корректным: `EntityDireSlime` целиком (размеры, `setDead` без распада на мелких,
дроп, яркость), `SpawnUtil` (поиск площадки/жидкости/коллизии), `EntityAIRangedAttack` (тайминги атаки, дистанция),
`EntityAIMountedArrowAttack`, `ModelWitherCat`, `ModelDireSlime`, `RenderPrimedCharge`, `WailaCompat`,
`PacketHandler`, а также сверка ресурсов: все `enderzoo:`-текстуры, `sounds.json` (`direwolf.hurt/death/growl/howl`)
и ключи `en_US.lang` соответствуют тому, что запрашивает код; имена биомов/типов в `SpawnConfig_Core.xml` парсер
обрабатывает (`BASE_LAND_TYPES` — собственный массив парсера, неизвестный тип даёт warn, а не сбой загрузки).

### 0.4 Четвёртая волна: заряды, чары, спавн (v4.0.0)

| # | Проблема | Где | Как исправлено |
|---|---|---|---|
| 1 | Ender/Concussion заряды не работали, если отключён «спутывающий» заряд: сущность `EntityPrimedCharge` и пакет `PacketExplodeEffect` регистрировались только внутри `BlockConfusingCharge.create()`, а он вызывается лишь при `confusingChargeEnabled`. Итог: сущность не регистрируется (клиент о ней не знает, в NBT не сохраняется), а `sendToAllAround` отправляет незарегистрированный пакет — эффекта взрыва нет | `charge/BlockConfusingCharge.java`, `EnderZoo.preInit` | общая регистрация вынесена в `registerSharedParts()` (идемпотентно), вызывается из `preInit`, если включён хотя бы один заряд |
| 2 | ID чар не проверялся: занятый чужим модом id молча затирал его чары, а id за пределами массива (`> 255`) ронял игру при загрузке | `enchantment/Enchantments.java` | `resolveId()` проверяет диапазон и занятость, при конфликте пишет warn и берёт свободный id |
| 3 | Исключения измерений из `SpawnConfig_*.xml` работали только при включённом модификаторе сложности: обработчик `MobSpawnEventHandler` создавался под условием `enderZoo/globalDifficultyModifierEnabled`, хотя он же обслуживает `CheckSpawn` | `EnderZoo.postInit` | обработчик регистрируется всегда; сами модификаторы по-прежнему проверяют свои флаги |
| 4 | `onCheckSpawn` продолжал перебор записей после `Result.DENY` | `spawn/MobSpawnEventHandler.java` | выход из цикла по первой запрещающей записи; заодно исправлено имя `addjustBaseHealth` → `adjustBaseHealth` |

Проверено в этой волне и признано корректным: `EntityEnderminy` (обзор файла целиком, телепорт/взгляд/группа/дроп —
паритет с ванильным эндерменом), `EntityWitherCat` (рост/масштаб/модификаторы), `ItemGuardiansBow` (стрельба,
бесконечность, расход стрел), `BlockConfusingCharge`/`BlockConcussionCharge`/`BlockEnderCharge` (эффекты),
`PacketExplodeEffect`, `RenderPrimedCharge`, `RenderUtil`, `ModelDireSlime`, `ModelWitherCat`, `EnderZooTab`,
`ConfigFactoryEnderZoo`/`GuiConfigFactoryEnderZoo` (Forge сам приводит имена категорий к нижнему регистру, поэтому
`section.lc()` корректен), `MobSpawns`/`SpawnConfig` (загрузка и слияние записей), `BrewingUtil`.

### 0.3 Третья волна: Fallen Knight/Mount, Wither Witch, Dire Wolf, конфиг, рендеры (v3.0.0)

| # | Проблема | Где | Как исправлено |
|---|---|---|---|
| 1 | Верховой Fallen Mount наносил **двойной урон**: `super.attackEntityAsMob()` уже применяет урон, а следом вызывался `target.attackEntityFrom()` с тем же значением | `entity/EntityFallenMount.java` | возвращается результат `super`, второй удар убран (рёв коня остался) |
| 2 | Лук Стража при натяжении **перезаписывал FOV** (`fovEvt.newfov = 1 - ratio*mult`), из-за чего сбрасывались зум/спринт и картинка «дёргалась» | `item/ItemGuardiansBow.java` | значение масштабируется: `fovEvt.newfov *= ...` |
| 3 | Ведьма: `throwHealthPotion()` создавал `EntityPotion` с `null` в руке → `NullPointerException` в тике сущности | `entity/EntityWitherWitch.java` | проверка `null`, таймеры сбрасываются, исключение не возникает |
| 4 | Список котов ведьмы не чистился: `catDied()` вызывается только из `setDead()`, а деспавн/выгрузка чанка идут другим путём, мёртвым котам продолжали выдавать цели | `entity/EntityWitherWitch.java` | в `manageCats()` мёртвые записи удаляются через `Iterator` |
| 5 | `MobInfo` копировал `Config.<health/attack>` в поля enum при загрузке класса → правки через конфиг-GUI не применялись к новым мобам до перезапуска | `entity/MobInfo.java` | значения читаются геттерами при спавне (`applyAttributes`), плюс проверки на отсутствующий атрибут |
| 6 | То же для `EntityDireSlime.SlimeConf` (здоровье/урон/шанс размера) | `entity/EntityDireSlime.java` | `SlimeConf` хранит только размер, остальное — геттеры к `Config` |
| 7 | `GuardiansBowRenderer` рисовал на один проход больше, чем есть у предмета (`getRenderPasses(...) + 1` в условии `<`) → дублирующий проход | `item/GuardiansBowRenderer.java` | число проходов считается один раз и используется как верхняя граница |
| 8 | Ошибка регистрации рецепта `ItemConfusingDust` писалась в лог как «ItemWitheringDust» | `item/ItemConfusingDust.java` | исправлено сообщение |
| 9 | `EntityFallenKnight`: `NAME` не `final`, недостижимая ветка `case 4` (алмазный меч не мог выпасть: уровень 0..3) | `entity/EntityFallenKnight.java` | `final`, мёртвая ветка удалена |

Проверено в этой волне и признано корректным: `EntityFallenKnight` (спавн коня, `isMounted`, дроп, mobsinfo-дроп),
`EntityWitherWitch` (зелья/лечение, NBT котов, `setRevengeTarget`), `EntityDireWolf` (вой, групповое агро,
коллары, `setPosition`), `EntityConcussionCreeper`, `TeleportHelper`, `spawn/impl/*` (семантика `dimensionExclude`
корректна: `true` = «можно спавнить»), `vec/*`, `Config` (порядок секций, чтение id), `BrewingUtil`,
`ItemWitheringDust`, `RenderWitherWitch`, `RenderFallenMount`, `RenderEnderminy`, `RenderDireSlime`,
`RenderConcussionCreeper`, `GuardiansBowRenderer`, `DebugUtil` (только dev-среда).

---

## 1. Краткое резюме

Ender Zoo — небольшой (≈9,6 тыс. строк, 82 java-файла) контент-мод для Minecraft 1.7.10 / Forge,
добавляющий 8 мобов, 6 предметов, 3 блока-заряда, 2 зачарования, а также собственную XML-систему
управления спавном и модификаторы сложности.

**Общая оценка: код рабочий и структурно аккуратный, но это «музейный» код 2014–2019 годов.**
Архитектура слоистая и читаемая, сборка приведена к современным конвенциям GTNH (Gradle 9.4,
gtnhconvention 2.0.24, Spotless/Checkstyle), однако:

* логика содержит несколько реальных дефектов (утечка и возможный краш в `EntityDireWolf`,
  «мёртвые» ветки в ведьме, нестабильные entity ID);
* есть заметный технический долг: неиспользуемый пакет `potion/`, отладочный вывод в рантайме,
  захардкоженные побочные эффекты (OreDictionary), отсутствие тестов;
* локализация GUI конфига фактически отсутствует (ключи `enderzoo.config.*` не определены ни в одном `.lang`).

Критических (падающих на старте / портящих мир) проблем не найдено, но пункты P1 ниже стоит
исправить до следующего релиза.

---

## 2. Что анализировалось и ограничения

* Полный статический обзор всех 82 `.java` файлов (чтение + grep-метрики), ресурсов
  (`lang`, `textures`, `sounds`, `mcmod.info`, `SpawnConfig_*.xml`), конфигурации сборки и CI.
* **Сборка и тесты не запускались**: в песочнице нет JDK (`java: command not found`), а зависимости
  тянутся с GTNH Nexus, доступ к которому закрыт. Поэтому вывод «компилируется/не компилируется»
  в отчёте отсутствует — все замечания получены чтением кода.

---

## 3. Архитектура и структура

### 3.1 Пакеты (файлы / строки)

| Пакет | Файлов | LOC | Назначение |
|---|---|---|---|
| `crazypants.enderzoo` (корень) | 8 | 575 | `@Mod`-класс, прокси, `Log`, `IoUtil`, `PacketHandler`, creative tab |
| `config` | 5 | 1443 | Forge-конфиг (848 строк), GUI конфига, парсер XML-спавна |
| `entity` | 14 | 2961 | 8 мобов + утилиты (`EntityUtil`, `SpawnUtil`, `TeleportHelper`, `MobInfo`) |
| `entity/ai` | 7 | 867 | кастомные AI-таски (атака в ближнем бою, верхом, стрельба) |
| `entity/render` | 12 | 1054 | рендеры и модели |
| `charge` | 8 | 661 | блоки-заряды + `EntityPrimedCharge` + рендер |
| `item` | 7 | 594 | предметы, лук стражей, спавн-яйца |
| `potion` | 4 | 444 | **неиспользуемый** WIP-код (см. 5.10) |
| `spawn` / `spawn.impl` | 11 | 749 | XML-описания спавна, фильтры биомов/измерений |
| `enchantment`, `vec`, `waila` | 6 | 264 | зачарования, точки, интеграция с WAILA |

### 3.2 Поток инициализации

```
preInit:  иконка creative tab → Config.load() → регистрация 8 сущностей (MobInfo)
          → предметы → блоки (по флагам) → IMC-хук для WAILA
init:     proxy.load()  (клиент: рендеры, рендер лука)
postInit: Enchantments.getInstance() → MobSpawns.loadSpawnConfig() → рецепты
          → MobSpawnEventHandler (если включены модификаторы сложности)
```

Схема зрелая для 1.7.10: чистое разделение `CommonProxy`/`ClientProxy`, отсутствие mixin/AT
(максимальная портируемость), единая точка регистрации мобов через enum `MobInfo`,
маркерный интерфейс `IEnderZooMob` для WAILA, XML-конфиг спавна с фильтрами биомов и измерений.

### 3.3 Сборка и CI

* `build.gradle` — только плагин `com.gtnewhorizons.gtnhconvention`; версия, зависимости и
  публикация задаются через `gradle.properties` (MC 1.7.10, Forge 10.13.4.1614, Java 8,
  modern syntax отключён).
* Зависимости: `compileOnly` на WAILA 1.19.23:api и Mobs-Info 0.5.12-GTNH:dev — корректно,
  рантайм-зависимостей нет.
* CI: 5 workflow, все — тонкие обёртки над `GTNewHorizons/GTNH-Actions-Workflows`
  (`build-and-test`, `release-tags`, `optimize-images`, `label-test*`). Собственных тестов нет,
  `build-and-test` фактически = «компилируется + нет отчётов об ошибках».
* `jitpack.yml` присутствует (сборка через JitPack), `usesMavenPublishing = true`.

Вывод: инфраструктура в порядке и соответствует экосистеме GTNH; слабое место — полное
отсутствие автотестов на самую «умную» часть мода (парсер XML, конфиг, математика сложности).

---

## 4. Ключевые находки (по приоритету)

### P1 — дефекты, которые стоит исправить до релиза

**4.1. `EntityDireWolf`: статический список, наполняемый из конструктора**
`entity/EntityDireWolf.java:232-245`

```java
public static ArrayList<String> collarNames = new ArrayList<String>();
{                                   // ← НЕ static: инициализатор экземпляра
    count = Integer.parseInt(StatCollector.translateToLocal("entity.enderzoo.DireWolf.tags.count"));
    for (; count > 0; count--) collarNames.add(new String(...));
}
```

Последствия:
1. Каждый созданный волк добавляет ещё 17 строк в **общий статический** список → линейный рост
   памяти за сессию и 17 бесполезных аллокаций на каждый спавн.
2. `dropRareDrop` (`:251`) вызывает `rand.nextInt(collarNames.size())` без проверки на 0 —
   при пустом списке (нет ключа локализации / ошибка парсинга) это `IllegalArgumentException`
   прямо в момент смерти моба.
3. `Integer.parseInt(translateToLocal(...))` (`:237`) выполняется в конструкторе: если ключ не
   переведён (например, на стороне, где `.lang` не загружен), прилетает `NumberFormatException`
   → сущность вообще не сможет появиться.
4. `new String(String)` — лишняя копия (мелочь, но симптом).

Рекомендация: ленивая статическая инициализация с кэшем, `try/catch` вокруг `parseInt` с
fallback-списком, проверка `collarNames.isEmpty()`, `worldObj.rand` вместо `rand`.

**4.2. Нестабильные ID сущностей**
`EnderZoo.java:120-127`

```java
int entityID = EntityRegistry.findGlobalUniqueEntityId();
EntityRegistry.registerGlobalEntityID(mob.getClz(), mob.getName(), entityID, bg, fg);
EntityRegistry.registerModEntity(mob.getClz(), mob.getName(), entityID, this, 64, 3, true);
```

* ID выдаётся «первым свободным» при каждом запуске и зависит от порядка загрузки модов:
  любой добавленный/удалённый мод в сборке сдвигает номера. Для уже созданного мира это означает
  смену ID → мобы в чанках могут стать «чужими»/исчезнуть, ломаются данные о спавне.
* Пул, из которого FML выдаёт ID (`EntityRegistry.availableIndicies`), ограничен значениями 1–254,
  поэтому «штатные» автоматические ID всегда в этом диапазоне; фиксированный ID тоже должен быть
  в нём (0 и 255 зарезервированы).
* Глобальный ID используется и как mod-entity id (слот в таблице мода) — технически работает,
  но не по конвенции и затрудняет диагностику.
* В лог ничего не пишется, поэтому в случае конфликта ID разбираться нечем.

Рекомендация: фиксированные ID из конфига (как принято в GTNH-модах) либо, минимум,
`Log.info` с фактически выданными ID и предупреждение о смене таблицы.

**4.3. Глобальный модификатор сложности по умолчанию включён и трогает чужих мобов**
`config/Config.java` (`globalDifficultyModifierEnabled = true`),
`spawn/MobSpawnEventHandler.java:36-140`

* Мод по умолчанию меняет `maxHealth` и `attackDamage` **всех** `IMob` в мире — включая мобов
  других модов и боссов. В сборке это почти гарантированный источник конфликтов и баг-репортов
  «моб X умер не с тем количеством HP».
* Реализация через `EntityJoinWorldEvent` + отложенное применение на `ServerTickEvent.END`
  (`toApplyEZ` / `toApplyOthers`) корректна, но списки **статические** (`:40-41`) и не очищаются
  при выгрузке мира: ссылки на сущности живут до следующего тика, а при смене мира/перезапуске
  в одном JVM возможны «залипшие» объекты.
* Маркер применённых модификаторов пишется в `entity.getEntityData()` — при повторном заходе
  в мир (повторный `EntityJoinWorldEvent`) повторного применения не будет, это плюс.
* `addjustBaseHealth` (`:150`) меняет базу атрибута, но не пересчитывает `getMaxHealth()` у
  уже заспавненных мобов других модов с модификаторами брони/зелий — поведение непредсказуемо.

Рекомендация: `globalDifficultyModifierEnabled = false` по умолчанию; применять только к
мобам из whitelist/без неймспейса чужого мода; списки сделать полями экземпляра и очищать по
`WorldEvent.Unload`.

### P2 — заметный технический долг и потенциальные баги

**4.4. `MobSpawns`: неидемпотентная загрузка и «мёртвые» записи**
`spawn/MobSpawns.java:19, 40-52`

* `PRINT_DETAIL` — `static final`, снятый при загрузке класса: после перезагрузки конфига
  (`OnConfigChangedEvent`) значение не обновится.
* `spawnEntries.add(entry)` (`:45`) выполняется **до** проверки, что моб зарегистрирован
  (`:50-52`) — в списке остаются записи, по которым нечего удалять/добавлять, а
  `MobSpawnEventHandler.onCheckSpawn` всё равно их перебирает.
* `loadSpawnConfig()` вызывается из `postInit` и (при перезагрузке конфига) может вызваться
  повторно — список не очищается, записи дублируются.
* Сам `onCheckSpawn` — линейный проход по всем записям на **каждую** попытку спавна любого моба
  мира и сравнение строк. На больших сборках это лишняя нагрузка; стоит сделать `Map<String, List<ISpawnEntry>>`.

**4.5. Загрязнение OreDictionary**
`EnderZoo.java:155, 171, 187` — `OreDictionary.registerOre("sand", <ванильный песок>)`
вызывается внутри `addRecipes()` при каждом включённом заряде (то есть до трёх раз) и только
при отсутствии `dreamcraft`. Это глобальный побочный эффект, влияющий на рецепты **всех** модов;
должно быть однократным и, желательно, под флагом конфига.

**4.6. Reflection на ванильных полях крипера**
`entity/EntityConcussionCreeper.java:29-35` — `ReflectionHelper.findField(EntityCreeper.class,
"timeSinceIgnited", "field_70833_d")` выполняется **в конструкторе каждой** сущности: дорого и
хрупко (ломается при смене маппингов/других ядрах). При неудаче моб просто не взрывается —
без внятной диагностики игроку. Кэшируйте `Field` в статике один раз, при ошибке логируйте
`Log.error` один раз и отключайте поведение явно.

**4.7. `TeleportHelper`: общий `Random` и смещённое распределение**
`entity/TeleportHelper.java:16, 20`

```java
private static Random rand = new Random();                       // общий на весь мод
double d1 = entity.posY + rand.nextInt(distance + 1) - distance / 2;
```
* `Random` не привязан к `worldObj.rand` → недетерминизм и потенциальные проблемы при
  многопоточных вызовах (несколько измерений/асинхронные моды).
* По Y распределение смещено вверх: `0..distance` минус `distance/2`.
* `EntityConcussionCreeper:68-70` крутит до 20 попыток телепорта **для каждой** живой сущности
  в кубе ±`explosionRange`, каждый раз строя/проверяя `AxisAlignedBB` — заметный выброс нагрузки
  в момент взрыва в толпе.

**4.8. Ведьма: дубли и «мёртвые» ветки**
`entity/EntityWitherWitch.java`

* `:66-67` — `tasks.addTask(1, new EntityAISwimming(this))` добавлен дважды.
* `:108` — `int numDrops = rand.nextInt(1) + 1;` → всегда 1 (вероятно, задумывалось `nextInt(2)`).
* `:256-257` — `rand.nextInt(maxCats + 1)` с последующим `Math.max(..., minCats)` даёт
  смещённое к минимуму распределение (не баг, но не то, что обычно ожидают от min/max в конфиге).
* `:266` — `return` вместо `continue` в цикле спавна котов: при неудачном поиске места
  спавн остальных котов прекращается.

**4.9. Конфиг, «замороженный» в объектах**
`item/ItemGuardiansBow.java:34-37` — параметры лука (`drawTime`, `damageBonus`, `forceMultiplier`,
`fovMultiplier`) копируются в `final`-поля при создании предмета: изменения в GUI конфига
применятся только после перезапуска. Аналогично `EntityDireSlime.SlimeConf` и `MobInfo.VALUES`
фиксируют значения на момент инициализации класса (работает, пока `Config.load()` идёт раньше —
это неявная и хрупкая зависимость от порядка статической инициализации).

**4.10. Мёртвый код и отладка**

* Пакет `potion/`: три WIP-класса (`ItemPotionEZ_WIP`, `EntityPotionEZ_WIP`,
  `RenderPotionEntity_WIP`) нигде не регистрируются — единственное упоминание
  закомментировано в `ClientProxy.java:71`. Удалить или довести до рабочего состояния.
  Четвёртый файл пакета, `BrewingUtil`, наоборот, активно используется ведьмой
  (`EntityWitherWitch.java:46-47, 172-184`) и должен остаться.
* Закомментированный отладочный спам `EnderZoo.java:95-110` (8× `System.err.println`).
* `System.out.println` в рантайме: `charge/EntityPrimedCharge.java:67`,
  `entity/render/RenderDirewolf.java:32` (внутри `if (debugCounter == 4)` — заодно пересоздаёт
  модель на лету), `spawn/MobSpawns.java` (`printBiomeNames`) → использовать `Log`.
* `DebugUtil` — включённый по коду механизм отладки, но `setEnabled(true)` закомментирован;
  фактически не используется.

### P3 — мелочи, совместимость, косметика

| # | Где | Что |
|---|---|---|
| 4.11 | `GuiConfigFactoryEnderZoo.java:26-38` + все `.lang` | Ключи `enderzoo.config.title` и `enderzoo.config.<section>` **не определены ни в одном** языке → в GUI конфига сырые ключи. Описания опций (`config.get*` comment) не локализованы вообще. |
| 4.12 | `lang/` | Покрытие: `en_US` 44 ключа, `zh_CN` 43, `ru_RU` 24, `de_DE` 23, `fr_*` ~25, `pt_BR` 8. В `ru_RU` отсутствуют `entity.enderzoo.DireSlime.name`, `item.enderZooIcon.name`, все `DireWolf.tags.*`. WAILA-описания есть только у 4 мобов из 8. |
| 4.13 | `resources/mcmod.info` | Устаревшие метаданные: `url = https://www.enderio.com`, `description = More Mobs`, один автор, нет `dependencies`. |
| 4.14 | `textures/blocks/New folder/` | Каталог с пробелом в имени и 3 неиспользуемыми PNG; также не используются `blockStructureMarker.png`, `itemStructureTool.png`. |
| 4.15 | `item/ItemSpawnEgg.java:62-90` | Meta предмета = `ordinal()` из `MobInfo` — при переупорядочивании enum сломается совместимость сохранений. |
| 4.16 | `entity/EntityDireWolf.java:264-272` | Ручной пересчёт `boundingBox` в `setPosition` — легко разъедется при смене модели. |
| 4.17 | `entity/EntityEnderminy.java:38` | `public static String NAME` (не `final`) — глобально изменяемое состояние. |
| 4.18 | `config/SpawnConfigParser.java:56-66` | `SAXParserFactory` без защиты от XXE/DTD (файлы локальные, риск низкий, но `setFeature`-гард стоит добавить). |
| 4.19 | `waila/WailaCompat.java:50-56` | Цикл по `desc.N` останавливается на первом пропуске — «дырки» в нумерации молча обрезают подсказку. |
| 4.20 | `config/Config.java` | 848 строк, 158 обращений `config.get*`, значения по умолчанию магическими числами, нет валидации (отрицательные/ >1 вероятности, нулевые размеры групп) — опечатка в конфиге даёт странное поведение вместо ошибки. |

---

## 5. Что сделано хорошо

* Чистое разделение слоёв и предсказуемая точка входа; мобы однотипно описываются `MobInfo`.
* Никаких mixin/access transformer → мод переносим и не конфликтует с ядрами.
* XML-система спавна (core/user, фильтры биомов и измерений, `remove`-записи) — сильная фича,
  редко встречающаяся у моб-модов; парсер аккуратно отделён от модели.
* Собственные AI-таски вместо копипасты ванильных, единый `Log`, `IoUtil` для чтения ресурсов.
* Сборка на современных конвенциях GTNH, Spotless/Checkstyle включены, зависимости `compileOnly`.

---

## 6. План работ (предложение)

### Быстрые победы (≈0,5–1 день, низкий риск)
1. `EntityDireWolf`: вынести `collarNames` в ленивую статику, защитить `parseInt` и `nextInt`.
2. `EntityWitherWitch`: убрать дубль `EntityAISwimming`, исправить `nextInt(1)`, `return`→`continue`.
3. Удалить пакет `potion/` (или пометить `@Deprecated` и вынести в отдельную ветку), убрать
   `System.out.println`, закомментированный спам в `EnderZoo.java`.
4. Добавить ключи `enderzoo.config.*` в `en_US` (и `ru_RU`), дописать недостающие имена мобов.
5. Обновить `mcmod.info`; удалить `textures/blocks/New folder` и неиспользуемые PNG.

### Средний приоритет (2–4 дня)
6. Стабильные ID сущностей из конфига + логирование выданных ID и предупреждение о миграции.
7. `MobSpawns`: идемпотентная перезагрузка (очистка списка, валидация до добавления),
   индекс `Map<String, List<ISpawnEntry>>`, `PRINT_DETAIL` читать из конфига в момент вызова.
8. `globalDifficultyModifierEnabled = false` по умолчанию + whitelist/blacklist мобов;
   списки `toApply*` — поля экземпляра, очистка по `WorldEvent.Unload`.
9. Кэшировать `Field` в `EntityConcussionCreeper`; ограничить число попыток телепорта,
   перейти на `worldObj.rand`, выровнять распределение по Y.
10. Однократная регистрация `sand` в OreDictionary (и только если мод действительно этого требует).
11. Валидация значений конфига (clamp/`Log.warn`).

### Крупнее (1–2 недели)
12. Юнит-тесты (JUnit через gtnhconvention): `SpawnConfigParser` (корректный/битый XML,
    merge core+user, `remove`), математика модификаторов сложности, `SlimeConf`.
13. Генерация конфига из описаний (аннотации/таблица) вместо 848 строк ручных геттеров;
    авто-локализация описаний опций.
14. Прогон `runServer` в CI (headless) как smoke-тест инициализации мода — ловит большинство
    крашей вроде `4.1`.

---

## 7. Приложение: метрики

| Метрика | Значение |
|---|---|
| Java-файлов / строк | 82 / 9 612 |
| Крупнейшие классы | `Config` 848, `EntityEnderminy` 463, `EntityFallenKnight` 455, `SpawnConfigParser` 440 |
| Мобы | 8 (`Enderminy`, `ConcussionCreeper`, `FallenKnight`, `FallenMount`, `WitherWitch`, `WitherCat`, `DireWolf`, `DireSlime`) |
| Предметы / блоки / зачарования | 6 / 3 / 2 |
| Опций конфига | ≈158 обращений `config.get*` |
| Ресурсы | 34 PNG (100 KB), 6 OGG (132 KB), 7 `.lang` |
| Тесты | отсутствуют |
| `catch (Exception …)` | 14 (в основном с `printStackTrace`) |
| TODO/FIXME/WIP | 2 реальных (`EntityWitherCat:307`, пакет `potion`) |
