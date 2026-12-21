package com.walhsys.foldduo

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * v74 (Barney): in-app changelog, every version from
 * now on. STANDING PROCESS: each new version adds an
 * entry at the top of [changelogEntries] (and to
 * CHANGELOG.md) and bumps CURRENT_VERSION_CODE.
 * v77 (Barney): no What's new pop-up — changelog
 * history lives in Settings only.
 * Body in English + Hungarian; chrome translated.
 */
const val CURRENT_VERSION_CODE = 134

data class ChangelogEntry(val version: String,
                          val code: Int,
                          val titleEn: String,
                          val bodyEn: String,
                          val titleHu: String,
                          val bodyHu: String)

val changelogEntries = listOf(
    ChangelogEntry("0.128.0", 134,
        "Back to the v125 look, dock and capsule fixed",
        "\u2022 Everything visual is back exactly as v125 \u2014 the smaller dock icons and other changes from the last two builds are reverted.\n\u2022 The taskbar dock background no longer stretches beside the App Library: the taskbar copy is pinned to the exact size the home dock wraps to, so no window can stretch it. Icon size is unchanged.\n\u2022 The Live Capsule retracts smoothly again: its container was shrinking to the mini size the instant retract started, crushing the animation so the card vanished and the pill popped in. The container now holds through the whole morph, with one clipped crossfade inside it.\n\u2022 The App Library always starts at the top, including after an update (the pre-update scroll position was being restored into the fresh process).\n\u2022 No permission or default change: installs straight over the previous version with everything preserved, and the Google Play bundle and release pack are updated with this build.",
        "Vissza a v125 kin\u00e9zethez, dokk \u00e9s kapszula jav\u00edtva",
        "\u2022 Minden l\u00e1tv\u00e1ny pontosan olyan, mint a v125-ben \u2014 a kisebb dokkikonok \u00e9s az utols\u00f3 k\u00e9t build egy\u00e9b v\u00e1ltoztat\u00e1sai visszavonva.\n\u2022 A t\u00e1lca dokkj\u00e1nak h\u00e1ttere t\u00f6bb\u00e9 nem ny\u00falik meg az Alkalmaz\u00e1sk\u00f6nyvt\u00e1r mellett: a t\u00e1lca m\u00e1solata pontosan a kezd\u0151k\u00e9perny\u0151s dokk m\u00e9ret\u00e9re van r\u00f6gz\u00edtve, \u00edgy semmilyen ablak nem ny\u00fajthatja meg. Az ikonm\u00e9ret v\u00e1ltozatlan.\n\u2022 Az \u00c9l\u0151 Kapszula \u00fajra sim\u00e1n h\u00faz\u00f3dik vissza: a tart\u00e1lya a visszah\u00faz\u00f3d\u00e1s pillanat\u00e1ban mini m\u00e9retre zsugorodott, \u00f6sszenyomva az anim\u00e1ci\u00f3t, \u00edgy a k\u00e1rtya elt\u0171nt \u00e9s a pirula beugrott. A tart\u00e1ly most v\u00e9gig tartja a m\u00e9ret\u00e9t, egyetlen v\u00e1gott \u00e1tt\u0171n\u00e9ssel.\n\u2022 Az Alkalmaz\u00e1sk\u00f6nyvt\u00e1r mindig fel\u00fclr\u0151l indul, friss\u00edt\u00e9s ut\u00e1n is (a friss\u00edt\u00e9s el\u0151tti g\u00f6rget\u00e9si poz\u00edci\u00f3 vissza\u00e1llt az \u00faj folyamatba).\n\u2022 Nincs enged\u00e9ly- vagy alap\u00e9rtelmez\u00e9s-v\u00e1ltoz\u00e1s: egyenesben telep\u00fcl az el\u0151z\u0151 verzi\u00f3 f\u00f6l\u00e9, mindent meg\u0151rizve, \u00e9s a Google Play csomag \u00e9s kiad\u00e1si anyag is friss\u00fcl ezzel a builddel."),
    ChangelogEntry("0.125.0", 131,
        "Capsule expand fixed, diagnostics removed, Play-ready",
        "\u2022 The expanded Live Capsule no longer ghosts over the screen while it opens. It was running three animations at once \u2014 a crossfade, an unclipped size morph and a second size animation inside each bubble \u2014 so both cards showed translucent at full size over whatever was underneath. Now there is one clipped opening animation and nothing else.\n\u2022 Diagnostics are gone from Settings, along with the diagnostic log itself: no overlay/capsule/taskbar/widget log is kept on the phone any more, and old diagnostic data is deleted on update.\n\u2022 Prepared for Google Play: a signed app bundle, a complete privacy policy and the full set of store declarations are ready in the project, with an in-app privacy summary under Settings \u203a Privacy & learning \u203a Your data. App backup is now fully off, so your layout and learning stay on this phone.\n\u2022 No permission, default or layout change: installs straight over the previous version with everything preserved.",
        "Kapszula-kinyitás javítva, diagnosztika eltávolítva, Play-kész",
        "\u2022 A kinyitott Élő Kapszula többé nem szellemképként jelenik meg a képernyő felett nyitás közben. Egyszerre három animáció futott \u2014 áttűnés, vágatlan méretváltás és egy második méretanimáció minden buborékban \u2014, így mindkét kártya áttetszően, teljes méretben látszott az alatta lévő tartalom felett. Most egyetlen vágott nyitóanimáció van, semmi más.\n\u2022 A diagnosztika eltűnt a Beállításokból, magával a diagnosztikai naplóval együtt: többé nem marad overlay/kapszula/tálca/widget napló a telefonon, a régi diagnosztikai adatok frissítéskor törlődnek.\n\u2022 Előkészítve a Google Playre: aláírt app bundle, teljes adatvédelmi szabályzat és a teljes áruházi nyilatkozatcsomag készen áll a projektben, alkalmazáson belüli adatvédelmi összefoglalóval a Beállítások \u203a Adatvédelem és tanulás \u203a Az adataid alatt. Az alkalmazás biztonsági mentése most teljesen ki van kapcsolva, így az elrendezés és a tanulás ezen a telefonon marad.\n\u2022 Nincs engedély-, alapértelmezés- vagy elrendezésváltozás: egyenesben települ az előző verzió fölé, mindent megőrizve."),
    ChangelogEntry("0.124.0", 130,
        "Performance and battery pass",
        "\u2022 Boo(k) now ships as a proper release build: non-debuggable, code and resources shrunk and optimised by R8, signed with the same key so it installs straight over the previous version with everything preserved. Until now every build was a debuggable debug build, which Android runs with debug overhead and compiles less aggressively.\n\u2022 Notification churn no longer re-parses the whole shade on every event: shade re-seeds are coalesced, unchanged notifications are not re-posted to the capsule, the media brand colour is cached per app, and duplicate diagnostics lines no longer rewrite their log file many times a second.\n\u2022 Recents refresh incrementally: only usage events since the last query are scanned and merged, instead of re-scanning seven days on every resume and taskbar summon. The taskbar uses the cached app inventory (single-flight) instead of reloading every app per summon, and its keyboard sampling slows down while hidden.\n\u2022 App-inventory fingerprinting runs at most every five minutes when nothing changed (installs and removals still appear instantly via live callbacks). A failing Discover feed or weather fetch backs off for five minutes instead of retrying on every visit; pull-to-refresh still forces. One prefs write per app launch instead of three.\n\u2022 No feature, default or visual change: everything works exactly as before, just with less background work.",
        "Teljesítmény- és akkumulátor-optimalizálás",
        "\u2022 A Boo(k) most valódi kiadási buildként érkezik: nem hibakereshető, a kódot és erőforrásokat az R8 zsugorítja és optimalizálja, ugyanazzal a kulccsal aláírva, így egyenesen az előző verzióra települ, mindent megőrizve. Eddig minden build hibakereshető debug build volt, amelyet az Android debug többletterheléssel futtat és kevésbé agresszíven fordít.\n\u2022 Az értesítési forgalom többé nem elemzi újra az egész értesítési sávot minden eseménynél: az újra-seedelés összevonódik, a változatlan értesítések nem kerülnek újra a kapszulába, a média márkaszíne alkalmazásonként gyorsítótárazott, az ismétlődő diagnosztikai sorok pedig nem írják újra a naplófájlt másodpercenként többször.\n\u2022 A legutóbbiak növekményesen frissülnek: csak az utolsó lekérdezés óta történt használati események vizsgálódnak és olvadnak össze, ahelyett hogy minden visszatéréskor és tálca-előhíváskor hét napot újra kellene pásztázni. A tálca a gyorsítótárazott alkalmazáskészletet használja (egyszerre egy betöltés), nem tölt be minden alkalmazást előhívásonként, billentyűzet-mintavétele pedig rejtve lelassul.\n\u2022 Az alkalmazáskészlet ujjlenyomata legfeljebb ötpercenként fut, ha semmi nem változott (a telepítések és eltávolítások továbbra is azonnal megjelennek élő visszahívásokkal). A hibás Discover-hírfolyam vagy időjárás-lekérés öt percig visszalép, ahelyett hogy minden látogatáskor újrapróbálkozna; a húzásra frissítés továbbra is kényszerít. Alkalmazásindításonként egy beállítás-írás három helyett.\n\u2022 Nincs funkció-, alapértelmezés- vagy látványváltozás: minden pontosan úgy működik, mint korábban, csak kevesebb háttérmunkával."),
    ChangelogEntry("0.123.0", 129,
        "Trigger handle centred on the dock, matches light apps",
        "\u2022 The taskbar trigger handle now always sits vertically in the middle of the dock, wherever you move the dock. Before, moving the dock down sent the handle way too far down (D\u00e1vid): the trigger travelled the full rail height while the dock itself travels the rail minus its own height, so it overshot by roughly double. Boo(k) now measures the real dock centre on the home screen and puts the handle exactly there.\n\u2022 Over a very light or white app (like Google), the trigger handle turns light with dark dots, like light system mode, instead of standing out as a grey pill; over a dark app it turns dark. It reads the foreground app's declared theme background \u2014 no screenshot and no window content is ever read. Apps whose in-app theme toggle disagrees with their declared theme may not match.",
        "A foganty\u00fa a dokk k\u00f6zep\u00e9n, illeszkedik a vil\u00e1gos alkalmaz\u00e1sokhoz",
        "\u2022 A t\u00e1lca foganty\u00faja most mindig f\u00fcgg\u0151legesen a dokk k\u00f6zep\u00e9n \u00fcl, b\u00e1rhova mozgatod a dokkot. Kor\u00e1bban a dokk lefel\u00e9 mozgat\u00e1sa a foganty\u00fat sokkal t\u00fal messzire vitte le (D\u00e1vid): a foganty\u00fa a teljes s\u00ednmagass\u00e1got utazta be, mik\u00f6zben maga a dokk a s\u00edn m\u00ednusz saj\u00e1t magass\u00e1g\u00e1t, \u00edgy nagyj\u00e1b\u00f3l dupl\u00e1n t\u00fall\u0151tt. A Boo(k) most megm\u00e9ri a dokk val\u00f3di k\u00f6zep\u00e9t a kezd\u0151k\u00e9perny\u0151n, \u00e9s pontosan oda teszi a foganty\u00fat.\n\u2022 Nagyon vil\u00e1gos vagy feh\u00e9r alkalmaz\u00e1s felett (mint a Google) a foganty\u00fa vil\u00e1goss\u00e1 v\u00e1lik s\u00f6t\u00e9t pontokkal, mint vil\u00e1gos rendszerm\u00f3dban, ahelyett hogy sz\u00fcrke pirulak\u00e9nt kiugrana; s\u00f6t\u00e9t alkalmaz\u00e1s felett els\u00f6t\u00e9t\u00fcl. Az el\u0151t\u00e9rben l\u00e9v\u0151 alkalmaz\u00e1s deklar\u00e1lt t\u00e9mah\u00e1tter\u00e9t olvassa \u2014 sosem k\u00e9sz\u00fcl k\u00e9perny\u0151fot\u00f3, \u00e9s ablak tartalma sem olvashat\u00f3. Azok az alkalmaz\u00e1sok, amelyek bels\u0151 t\u00e9mav\u00e1lt\u00f3ja elt\u00e9r a deklar\u00e1lt t\u00e9m\u00e1jukt\u00f3l, esetleg nem illeszkednek."),
    ChangelogEntry("0.122.0", 128,
        "Split screen removed, pop-up window stays",
        "\u2022 Split screen is gone: from the taskbar menu, the dock long-press menu and taskbar drag. Android gives a third-party launcher no reliable way to force Samsung split-screen \u2014 in testing the selected app did not even open and the wrong app came back full screen, so rather than keep a broken entry it is removed.\n\u2022 Pop-up window stays everywhere it worked: taskbar and dock long-press menus, and dragging a taskbar icon up.\n\u2022 The split-screen diagnostics card is removed too.",
        "Osztott képernyő eltávolítva, előugró ablak marad",
        "\u2022 Az osztott képernyő eltűnt: a tálca menüjéből, a dokk hosszú nyomásos menüjéből és a tálca húzásából. Az Android nem ad megbízható módot egy külső indítónak a Samsung osztott képernyő kényszerítésére \u2014 teszteléskor a kiválasztott alkalmazás meg sem nyílt, és rossz alkalmazás tért vissza teljes képernyőn, ezért a hibás bejegyzés helyett inkább eltávolítottuk.\n\u2022 Az előugró ablak mindenhol marad, ahol működött: a tálca és a dokk hosszú nyomásos menüjében, és a tálca ikon felfelé húzásakor.\n\u2022 Az osztott képernyős diagnosztikai kártya is eltávolítva."),
    ChangelogEntry("0.121.0", 127,
        "Smooth dock-height drag, reset restores the trigger",
        "\u2022 Dragging the side dock up or down in page edit is smooth now: the dock follows your finger continuously and snaps on release (with a gentle magnet back to the default height). Before, the drag restarted on every movement and the handle stuttered through the dock icons.\n\u2022 Reset position & height now restores the taskbar trigger handle to exactly where it always was. It had moved way further up after a reset, because it was centred on the dock's biased height instead of its original centred anchor; moving the dock still moves the trigger by the same amount. Reset position & height is also in the main Dock settings now, not only the page-edit menu.\n\u2022 The taskbar background runs the full height of the screen again when the dock is moved, instead of shifting and stopping short.\n\u2022 Taller phones get a proportionally bigger dock move range; the dock can never overlap the capsule or search buttons or leave the screen at either extreme.",
        "Sima dokkmagasság-húzás, visszaállítás helyreállítja a fogantyút",
        "\u2022 Az oldalsó dokk fel-le húzása oldal-szerkesztésben most sima: a dokk folyamatosan követi az ujjadat, és elengedéskor bepattan (enyhe mágnessel az alapértelmezett magasság felé). Korábban a húzás minden mozdulatra újraindult, és a fogantyú akadozva haladt át a dokk ikonjain.\n\u2022 A Pozíció és magasság visszaállítása most pontosan oda teszi vissza a tálca fogantyúját, ahol mindig is volt. Visszaállítás után sokkal feljebb került, mert a dokk eltolt magasságára középpontosult az eredeti középső horgonya helyett; a dokk mozgatása továbbra is ugyanannyival mozgatja a fogantyút. A Pozíció és magasság visszaállítása most a fő Dokk beállításokban is ott van, nem csak az oldal-szerkesztés menüjében.\n\u2022 A tálca háttere a dokk mozgatásakor újra a képernyő teljes magasságában fut, ahelyett hogy eltolódna és rövidebb lenne.\n\u2022 A magasabb telefonok arányosan nagyobb dokkmozgatási tartományt kapnak; a dokk egyik végletben sem takarhatja a kapszulát vagy a keresőgombokat, és nem hagyhatja el a képernyőt."),
    ChangelogEntry("0.120.0", 126,
        "Slab phones stay portrait, like a cover screen",
        "\u2022 Boo(k) no longer rotates to landscape on a normal slab phone: it now behaves exactly like a foldable cover screen, portrait only, on the home screen, in Settings and in safe mode. The old portrait lock only applied on foldable or large devices, so a slab was left free to follow the rotation sensor (D\u00e1vid).\n\u2022 A foldable inner screen (and a tablet) still rotates freely, landscape included; folding back to the cover screen locks portrait again. Split-screen panes are never forced.\n\u2022 Search and the taskbar App Library opened over another app keep the orientation they were opened in on slab/cover screens: portrait from home, matching a landscape app underneath instead of rotating the whole display there and back.\n\u2022 Diagnostics now shows the display smallest width, foldable detection and the orientation decision, so one screenshot proves which surface Boo(k) thinks it is on.\n\u2022 Leaving the App Library now returns it to the top of its scroll for the next open, alongside the existing category/edit/sort reset.\n\u2022 The page-edit Dock menu has an All dock settings button that deep-links straight to Home screen \u203a Dock in Settings, instead of leaving the rest of the dock options to be hunted for.\n\u2022 Swiping the taskbar away while the App Library is open now retracts both at the same time. Taskbar and Library share one locked state (hidden / taskbar / taskbar+Library), so the Library can no longer be left orphaned on screen with the taskbar off.\n\u2022 Widget editing is one clean panel only \u2014 panels can no longer stack over each other, chip rows line up, and the hand-slide sizing handles are gone; Width / Height options do the sizing. Suggested sizes with the same Width / Height rows as every other widget.\n\u2022 The Dock menu gains Reset position & height, restoring the default dock side and height in one tap.",
        "A hagyom\u00e1nyos telefon portr\u00e9ban marad, mint egy k\u00fcls\u0151 kijelz\u0151",
        "\u2022 A Boo(k) t\u00f6bb\u00e9 nem fordul fekv\u0151be hagyom\u00e1nyos telefonon: most pontosan \u00fagy viselkedik, mint egy hajl\u00edthat\u00f3 k\u00fcls\u0151 kijelz\u0151je, csak portr\u00e9ban, a kezd\u0151k\u00e9perny\u0151n, a Be\u00e1ll\u00edt\u00e1sokban \u00e9s biztons\u00e1gos m\u00f3dban is. A r\u00e9gi portr\u00e9z\u00e1r csak hajl\u00edthat\u00f3 vagy nagy eszk\u00f6z\u00f6n \u00e9rv\u00e9nyes\u00fclt, \u00edgy a hagyom\u00e1nyos telefon szabadon k\u00f6vette a forgat\u00e1s\u00e9rz\u00e9kel\u0151t (D\u00e1vid).\n\u2022 A hajl\u00edthat\u00f3 bels\u0151 kijelz\u0151je (\u00e9s a tablet) tov\u00e1bbra is szabadon forog, fekv\u0151ben is; a k\u00fcls\u0151 kijelz\u0151re visszahajtva \u00fajra portr\u00e9ba z\u00e1rul. Az osztott k\u00e9perny\u0151 paneljei sosem k\u00e9nyszer\u00edtettek.\n\u2022 A keres\u00e9s \u00e9s a t\u00e1lca Alkalmaz\u00e1sk\u00f6nyvt\u00e1ra m\u00e1sik alkalmaz\u00e1s felett megnyitva megtartja a megnyit\u00e1skori t\u00e1jol\u00e1st hagyom\u00e1nyos/k\u00fcls\u0151 kijelz\u0151n: portr\u00e9t a kezd\u0151k\u00e9perny\u0151r\u0151l, \u00e9s illeszkedik az alatta l\u00e9v\u0151 fekv\u0151 alkalmaz\u00e1shoz, ahelyett hogy az eg\u00e9sz kijelz\u0151t oda-vissza forgatn\u00e1.\n\u2022 A Diagnosztika most mutatja a kijelz\u0151 legkisebb sz\u00e9less\u00e9g\u00e9t, a hajl\u00edthat\u00f3-felismer\u00e9st \u00e9s a t\u00e1jol\u00e1si d\u00f6nt\u00e9st, \u00edgy egy k\u00e9perny\u0151fot\u00f3 bizony\u00edtja, melyik fel\u00fcleten gondolja mag\u00e1t a Boo(k).\n\u2022 Az Alkalmaz\u00e1sk\u00f6nyvt\u00e1r elhagy\u00e1sa most vissza\u00e1ll\u00edtja a g\u00f6rget\u00e9st a tetej\u00e9re a k\u00f6vetkez\u0151 megnyit\u00e1shoz, a megl\u00e9v\u0151 kateg\u00f3ria/szerkeszt\u00e9s/rendez\u00e9s vissza\u00e1ll\u00edt\u00e1s mellett.\n\u2022 Az oldal-szerkeszt\u00e9s Dokk men\u00fcj\u00e9ben megjelent a Minden dokkbe\u00e1ll\u00edt\u00e1s gomb, amely egyenesen a Be\u00e1ll\u00edt\u00e1sok Kezd\u0151k\u00e9perny\u0151 \u203a Dokk oldal\u00e1ra visz.\n\u2022 A t\u00e1lca elp\u00f6ccint\u00e9se nyitott Alkalmaz\u00e1sk\u00f6nyvt\u00e1r mellett most mindkett\u0151t egyszerre visszah\u00fazza. A t\u00e1lca \u00e9s a K\u00f6nyvt\u00e1r egy z\u00e1rolt \u00e1llapotot oszt meg (rejtett / t\u00e1lca / t\u00e1lca+K\u00f6nyvt\u00e1r), \u00edgy a K\u00f6nyvt\u00e1r t\u00f6bb\u00e9 nem maradhat \u00e1rv\u00e1n a k\u00e9perny\u0151n kikapcsolt t\u00e1lc\u00e1val.\n\u2022 A widget-szerkeszt\u00e9s most egyetlen tiszta panel: a panelek nem halmoz\u00f3dhatnak egym\u00e1sra, a chip-sorok rendezetten \u00e1llnak, \u00e9s a k\u00e9zzel cs\u00fasztathat\u00f3 m\u00e9retez\u0151 foganty\u00fak elt\u0171ntek; a Sz\u00e9less\u00e9g / Magass\u00e1g opci\u00f3k m\u00e9reteznek. A Javasolt widget ugyanazokkal a Sz\u00e9less\u00e9g / Magass\u00e1g sorokkal m\u00e9retezhet\u0151, mint minden m\u00e1s widget.\n\u2022 A Dokk men\u00fcben megjelent a Poz\u00edci\u00f3 \u00e9s magass\u00e1g vissza\u00e1ll\u00edt\u00e1sa gomb, amely egy koppint\u00e1ssal vissza\u00e1ll\u00edtja az alap\u00e9rtelmezett dokkoldalt \u00e9s -magass\u00e1got."),
    ChangelogEntry("0.119.0", 125,
        "Widgets shrink too: Width/Height rows, scale down",
        "\u2022 Widget editing now has separate Width and Height rows, one cell at a time, so a widget can shrink one axis without the other. Explicit resize is no longer floored at the provider minimum: a weather widget whose declared minimum spans all 10 dense columns only ever offered 10-wide sizes while its content sat centred with wasted space both sides (D\u00e1vid). Drag the right/bottom edge pills or the corner handle to resize flexibly: it snaps to whole cells with a live preview and commits on release; the chips stay as the precise fallback. Automatic placement still never squashes a widget by itself.\n\u2022 Scale now goes down as well as up: 50% and 75% shrink the contents (and free grid cells) for widgets whose contents are too big, alongside 125%, 150% and 200%. The native size is stored, so returning to 100% restores the exact original span.\n\u2022 A 10-wide widget on a dense grid no longer shrinks back to 8 wide after a restart.\n\u2022 Split screen from the taskbar no longer collapses: without usage access the hand-back app was unknown, so finishing the trampoline removed the only occupant of its pane; it now hands back to Boo(k) home in that pane and only finishes once covered.\n\u2022 Flicking the taskbar away with an app menu open no longer leaves the menu orphaned over the App Library. The App Library title fits on narrow phones instead of truncating. In the widget edit panel beside a side dock, Done always fits and Remove never breaks mid-word (buttons wrap whole).\n\u2022 Side dock height is adjustable for tall phones: drag it on the rail in page edit or use the slider in Dock settings (with preview); the taskbar copy, its trigger and the Library handle follow, while search, capsule, page indicator and edit panels keep their anchors.\n\u2022 Settings \u203a About & access \u203a Diagnostics: overlay, capsule, taskbar, widget, split-screen and permission state plus the on-device log, in category cards.",
        "A widgetek zsugorodnak is: Szélesség/Magasság sorok, kicsinyítés",
        "\u2022 A widget-szerkesztés most külön Szélesség és Magasság sorokat kapott, cellánként, így a widget egy tengelyen is zsugorítható. Az explicit átméretezés többé nem korlátozódik a szolgáltató minimumára: egy időjárás-widget, amelynek deklarált minimuma mind a 10 sűrű oszlopot lefedi, csak 10 széles méreteket kínált, miközben a tartalma középen ült, mindkét oldalt pazarolt hellyel (D\u00e1vid). Húzd a jobb/alsó szélfogantyút vagy a sarokfogantyút rugalmas átméretezéshez: egész cellákra pattan, élő előnézettel, elengedéskor rögzül; a chipek maradnak pontos tartaléknak. Az automatikus elhelyezés továbbra sem nyom össze widgetet magától.\n\u2022 A Méretezés most lefelé is megy: az 50% és 75% kicsinyíti a tartalmat (és rácshelyet szabadít fel) azoknál a widgeteknél, amelyek tartalma túl nagy, a 125%, 150% és 200% mellett. A natív méret tárolódik, így a 100%-ra visszatérés pontosan az eredeti méretet állítja vissza.\n\u2022 Egy 10 széles widget sűrű rácson többé nem zsugorodik vissza 8 szélesre újraindítás után.\n\u2022 A tálcáról indított osztott képernyő többé nem omlik össze: használat-hozzáférés nélkül a visszaadó alkalmazás ismeretlen volt, így a trampolin befejezése eltávolította a panel egyetlen lakóját; most a Boo(k) kezdőképernyőnek ad vissza abban a panelben, és csak akkor fejeződik be, ha lefedték.\n\u2022 A tálca elpöccintése nyitott alkalmazásmenüvel többé nem hagyja a menüt árván az Alkalmazástár felett. Az Alkalmazástár címe keskeny telefonokon is kifér. A widget-szerkesztő panelben oldalsó dokk mellett a Kész mindig kifér, az Eltávolítás sosem törik szó közepén.\n\u2022 Az oldalsó dokk magassága állítható magas telefonokhoz: húzd a sínen oldal-szerkesztésben, vagy használd a csúszkát a Dokk beállításokban (előnézettel); a tálca másolata, fogantyúja és a Könyvtár-fogantyú követi, a keresés, kapszula, oldaljelző és szerkesztőpanelek megtartják horgonyukat.\n\u2022 Beállítások \u203a Névjegy és hozzáférés \u203a Diagnosztika: overlay, kapszula, tálca, widget, osztott képernyő és engedélyállapot plusz az eszközön lévő napló, kategóriakártyákban."),
    ChangelogEntry("0.118.0", 124,
        "Frameless widgets stay frameless, dense-grid sizing",
        "\u2022 Native widgets no longer get a hairline frame: a frameless weather widget stays frameless (D\u00e1vid circled the border added in v115). Suggested keeps only its own surface; edit/resize outlines unchanged.\n\u2022 Dense grids size widgets correctly: on a 10\u00d79 grid the page metrics clamped to 8 columns, inflating every cell so a 7\u00d75 widget overflowed and its content clipped. Metrics now honour the full 10-column grid and the provider is told the exact visible footprint.\n\u2022 Widgets keep their original physical size on dense grids: placement rounded a 2\u00d72 widget up to 4\u00d74 slots on a 10\u00d76 grid. It now uses the provider's real size (70n\u221230dp) and the nearest span, so a small widget stays small; already-placed widgets can be shrunk from their size options.\n\u2022 Bottom taskbar handle: tap and swipe-up both summon again. The handle sits above the gesture bar, so swiping up from it is ours and swiping up from the very edge stays the system home gesture.\n\u2022 Light scheme App Library is readable on a dark wallpaper: labels follow the sheet surface (dark text on a real light sheet backdrop instead of black on the wallpaper), white tiles sit on that sheet, and the handle follows the Boo(k) scheme instead of turning dark.",
        "Keret nélküli widgetek keret nélkül, sűrű rács méretezés",
        "\u2022 A natív widgetek többé nem kapnak vékony keretet: a keret nélküli időjárás-widget keret nélkül marad (D\u00e1vid bekarik\u00e1zta a v115-ben hozz\u00e1adott szeg\u00e9lyt). A Suggested csak a saj\u00e1t fel\u00fclet\u00e9t tartja; a szerkeszt\u00e9si/\u00e1tm\u00e9retez\u00e9si k\u00f6rvonalak v\u00e1ltozatlanok.\n\u2022 A s\u0171r\u0171 r\u00e1csok helyesen m\u00e9reteznek: 10\u00d79 r\u00e1cson az oldalmetrika 8 oszlopra korl\u00e1tozott, minden cell\u00e1t felf\u00fajva, \u00edgy egy 7\u00d75 widget t\u00falcsordult \u00e9s a tartalma lev\u00e1g\u00f3dott. A metrika most a teljes 10 oszlopos r\u00e1csot tiszteli, a szolg\u00e1ltat\u00f3 pedig a pontos l\u00e1that\u00f3 m\u00e9retet kapja.\n\u2022 Als\u00f3 T\u00e1lca foganty\u00fa: a koppint\u00e1s \u00e9s a felfel\u00e9 h\u00faz\u00e1s is el\u0151h\u00edvja. A foganty\u00fa a gesztuss\u00e1v felett van, \u00edgy a r\u00f3la h\u00faz\u00e1s a mi\u00e9nk, a leg sz\u00e9l\u00e9r\u0151l h\u00faz\u00e1s marad a rendszer f\u0151k\u00e9perny\u0151-gesztusa.\n\u2022 A vil\u00e1gos s\u00e9ma Alkalmaz\u00e1sk\u00f6nyvt\u00e1ra s\u00f6t\u00e9t h\u00e1tt\u00e9rk\u00e9pen is olvashat\u00f3: a feliratok a lap fel\u00fclet\u00e9t k\u00f6vetik (s\u00f6t\u00e9t sz\u00f6veg val\u00f3di vil\u00e1gos lapon, nem fekete a h\u00e1tt\u00e9rk\u00e9pen), a feh\u00e9r csemp\u00e9k ezen a lapon \u00fclnek, a foganty\u00fa pedig a Boo(k) s\u00e9m\u00e1t k\u00f6veti, nem s\u00f6t\u00e9t\u00fcl el."),
    ChangelogEntry("0.117.0", 123,
        "Brave widget sizing, handle closes taskbar",
        "\u2022 Widgets are no longer squashed to fit the page: a search-bar widget like Brave landed half its target width and rendered a tiny cropped icon row. Placement now density-scales the provider target size and never shrinks below three-quarters of its target width (it overflows to a new page instead), resize sizes never go below the provider minimum, and the frame corner radius is capped on one-row widgets so the curve cannot crop edge content. An already-squashed widget can be resized wider in page edit.\n\u2022 With only the taskbar open, its Library handle works both ways: swipe inward opens the App Library, swipe back toward the dock edge closes the taskbar.\n\u2022 The bottom taskbar handle now sits above the gesture navigation bar, like it already did with button navigation, instead of peeking from the very edge.",
        "Brave widget méretezés, fogantyú zárja a tálcát",
        "\u2022 A widgetek többé nem nyomódnak össze az oldalra illeszkedésért: egy keresősáv-widget, mint a Brave, a célméretének felén landolt, és apró, levágott ikonsort mutatott. Az elhelyezés most sűrűség szerint skálázza a szolgáltató célméretét, és sosem zsugorít a célszélesség háromnegyede alá (inkább új oldalra kerül), az átméretezési méretek sosem mennek a szolgáltató minimuma alá, a keret saroksugara pedig egysoros widgeteken korlátozott, hogy az ív ne vágja le a szélső tartalmat. Egy már összenyomott widget oldal-szerkesztésben szélesebbre méretezhető.\n\u2022 Ha csak a tálca van nyitva, a Könyvtár-fogantyúja mindkét irányba működik: befelé húzva megnyitja az Alkalmazáskönyvtárat, a dokk széle felé visszahúzva bezárja a tálcát.\n\u2022 Az alsó tálca fogantyúja most a gesztus-navigációs sáv felett ül, ahogy gombos navigációnál már eddig is, ahelyett hogy a leg széléről kukucskálna."),
    ChangelogEntry("0.116.0", 122,
        "Capsule above the taskbar",
        "\u2022 The Live Capsule is now the top layer over other apps: it sits above the taskbar and the taskbar App Library instead of peeking through them, and stays tappable there \u2014 tap or swipe the pancake to summon it without closing the taskbar first. Its position is unchanged.\n\u2022 Scrolling the expanded capsule now loops: next past the bottom card wraps to the top and previous past the top wraps to the bottom, in both bubbles.",
        "Kapszula a tálca felett",
        "\u2022 A Live Capsule most a legfelső réteg más alkalmazások felett: a tálca és a tálca Alkalmazáskönyvtára felett ül, ahelyett hogy átkukucskálna rajtuk, és ott is koppintható marad \u2014 koppints vagy húzd a palacsintát az előhíváshoz anélkül, hogy előbb bezárnád a tálcát. A pozíciója változatlan.\n\u2022 A kibontott kapszula görgetése most körbeér: a legalsó kártya után a következő a legfelsőre, a legfelső előtt az előző a legalsóra ugrik, mindkét buborékban."),
    ChangelogEntry("0.115.0", 121,
        "One icon mask everywhere, one widget frame",
        "\u2022 App icons are now clipped to the chosen icon shape on every surface \u2014 dock, taskbar, home pages, folders, App Library tiles, pickers and the capsule \u2014 exactly as search already did. Legacy square artwork (like Work) no longer shows square corners inside the squircle tile.\n\u2022 Every widget now shares one frame: the same corner radius and the same hairline border for native widgets, the built-in Suggested widget and the loading card, instead of Suggested carrying a border other widgets lacked.",
        "Egy ikonmaszk mindenhol, egy widgetkeret",
        "\u2022 Az alkalmazásikonok most minden felületen a választott ikonformára vannak vágva \u2014 dokk, tálca, kezdőoldalak, mappák, Alkalmazáskönyvtár-csempék, választók és a kapszula \u2014 pontosan úgy, ahogy a keresés már tette. A régi négyzetes grafika (mint a Work) többé nem mutat négyzetes sarkokat a squircle csempében.\n\u2022 Minden widget most egy keretet oszt meg: ugyanaz a saroksugár és ugyanaz a vékony szegély a natív widgeteknek, a beépített Suggested widgetnek és a betöltő kártyának, ahelyett hogy a Suggested olyan szegélyt viselne, ami a többi widgetről hiányzott."),
    ChangelogEntry("0.114.0", 120,
        "Explicit full-display capsule/Library windows, diagnostics",
        "\u2022 The expanded capsule and taskbar Library windows are now sized explicitly to the full physical display with full-screen window flags, instead of MATCH_PARENT, whose inset frame sat the capsule one status bar low and stopped the Library sheet above the navigation bar.\n\u2022 Settings \u203a About & access \u203a Version now shows overlay diagnostics (window geometry only, on-device) so placement can be checked from a screenshot.",
        "Explicit teljes képernyős kapszula/Könyvtár ablakok, diagnosztika",
        "\u2022 A kibontott kapszula és a tálca Könyvtárának ablaka most explicit módon a teljes fizikai kijelzőre méretezett, teljes képernyős ablakjelzőkkel, MATCH_PARENT helyett, amelynek beszúrt kerete egy állapotsávnyival lejjebb ültette a kapszulát, és a navigációs sáv felett állította meg a Könyvtár lapját.\n\u2022 A Beállítások \u203a Névjegy és hozzáférés \u203a Verzió most overlay-diagnosztikát mutat (csak ablakgeometria, eszközön), így az elhelyezés képernyőfotóról ellenőrizhető."),
    ChangelogEntry("0.113.0", 119,
        "Capsule calibration actually runs, Library under nav bar",
        "• The expanded capsule over other apps was still sitting one status bar lower than home: its self-calibration check could never pass on the inset full-screen window, so it silently never corrected. The check now accepts the real inset window and retries until layout settles, so the bubbles land on the exact home position.\n• The App Library sheet background now extends under the navigation bar like the taskbar does, instead of stopping above it with a black strip.",
        "A kapszula-kalibráció tényleg lefut, Könyvtár a navigációs sáv alatt",
        "• A kibontott kapszula más alkalmazások felett még mindig egy állapotsávnyival lejjebb ült, mint a kezdőképernyőn: az önkalibrációs ellenőrzése sosem mehetett át a beszúrt teljes képernyős ablakon, így csendben sosem korrigált. Az ellenőrzés most elfogadja a valódi beszúrt ablakot, és addig próbálkozik, amíg az elrendezés megállapodik, így a buborékok pontosan a kezdőképernyő pozíciójára kerülnek.\n• Az Alkalmazáskönyvtár lapjának háttere most a navigációs sáv alá is kiterjed, akárcsak a tálca, ahelyett hogy fekete csíkkal felette megállna."),
    ChangelogEntry("0.112.0", 118,
        "Capsule summon and placement fixed for good",
        "\u2022 The capsule opens from its edge pancake again after using the taskbar: the capsule window is never rebuilt above the taskbar any more, so it cannot go touch-dead. While the taskbar or Library is open the capsule waits underneath; as soon as it closes, the pancake is tappable again.\n\u2022 Expanded, minimised and pancake capsule now measure their actual on-screen position and self-correct to the exact home anchor, instead of guessing offsets \u2014 no more one-status-bar drop over other apps, and the pancake sits centred on the minimised bubble.\n\u2022 No more black strip with the app showing between the bottom-dock Library sheet and the dock: the sheet background now covers that gap, and the side rail matches the sheet with no divider seam.",
        "Kapszula-nyitás és -elhelyezés végleg javítva",
        "\u2022 A kapszula a tálca használata után is újra megnyílik a szélén lévő palacsintáról: a kapszula ablaka többé nem épül újra a tálca fölé, így nem válhat érintésre érzéketlenné. Amíg a tálca vagy a Könyvtár nyitva van, a kapszula alatta vár; amint bezárul, a palacsinta újra koppintható.\n\u2022 A kibontott, kicsinyített és palacsinta kapszula most megméri a tényleges képernyőpozícióját, és önkorrekcióval a pontos kezdőképernyő-horgonyra áll, ahelyett hogy eltolásokat találgatna \u2014 nincs többé egy állapotsávnyi esés más alkalmazások felett, a palacsinta pedig a kicsinyített buborék közepére kerül.\n\u2022 Nincs többé fekete csík az alkalmazás látszásával az alsó dokkos Könyvtár lapja és a dokk között: a lap háttere most lefedi azt a rést, az oldalsó sín pedig varrat nélkül illeszkedik a laphoz."),
    ChangelogEntry("0.111.0", 117,
        "Capsule overlay restored, safe anchor",
        "\u2022 The capsule over other apps is back in every mode: expanded, minimised and pancake. The overlay window no longer moves above the screen; the expanded bubbles sit at the home anchor inside a safe full-screen window.",
        "Kapszula-overlay visszaállítva, biztonságos horgony",
        "\u2022 A kapszula más alkalmazások felett minden módban visszatért: kibontva, kicsinyítve és palacsintaként is. Az overlay ablak többé nem mozdul a képernyő fölé; a kibontott buborékok a kezdőképernyő horgonyán ülnek egy biztonságos teljes képernyős ablakban."),
    ChangelogEntry("0.110.0", 116,
        "Capsule anchor locked, pancake summon, Library frame gap",
        "\u2022 The expanded capsule over other apps now lands on the exact home pixels: the overlay window may finally draw above the status-bar inset instead of being clamped one status bar lower. Minimised and pancake share the same measured anchor.\n" +
        "\u2022 With a bottom taskbar, the App Library sheet now leaves the same 8dp gap above the search buttons as on home instead of touching their frame.",
        "Kapszulahorgony rögzítve, palacsinta-előhívás, Könyvtár-keretrés",
        "\u2022 A kibontott kapszula más alkalmazások felett most pontosan a kezdőképernyő képpontjaira kerül: az overlay ablak végre az állapotsáv fölé is rajzolhat, nem szorul egy állapotsávnyival lejjebb. A kicsinyített és palacsinta állapot ugyanazt a mért horgonyt használja.\n" +
        "\u2022 Alsó tálcánál az Alkalmazáskönyvtár lapja most ugyanazt a 8dp rést hagyja a keresőgombok felett, mint a kezdőképernyőn, nem ér a keretükhöz."),
    ChangelogEntry("0.109.0", 115,
        "Capsule numbers aligned, pancake summon, gentle player close",
        "\u2022 Capsule timer and counts now share the exact +N optical centre.\n" +
        "\u2022 The edge pancake has a bigger centred touch area: tap or swipe inward to summon the capsule over other apps.\n" +
        "\u2022 The player X closes gently (pause, then one dismissal) so reopening the player should not show a black screen.",
        "Kapszulaszámok egy vonalban, palacsinta-előhívás, kíméletes lejátszó-bezárás",
        "\u2022 A kapszula időzítője és számai most pontosan a +N optikai közepén vannak.\n" +
        "\u2022 A szélső palacsintának nagyobb, középre igazított érintőfelülete van: koppints vagy húzz befelé a kapszula előhívásához más alkalmazások felett.\n" +
        "\u2022 A lejátszó X-e kíméletesen zár (szünet, majd egy elvetés), így a lejátszó újranyitása nem mutathat fekete képernyőt."),
    ChangelogEntry("0.108.0", 114,
        "Library header steady, capsule pancake summon fixed, reversible overswipe",
        "\u2022 The taskbar App Library looks the same every time it opens: full “App Library” title and the same category columns, whether or not a capsule is present. The capsule now pancakes beside the Library instead of crowding its header.\n" +
        "\u2022 The capsule pancake over other apps comes back out again: tap it or swipe inward from the edge to extend it.\n" +
        "\u2022 Overswipe into the App Library is reversible in the same gesture: without lifting your finger, swipe back to retract to the taskbar, and further back to hide it.\n" +
        "\u2022 System UI notifications no longer appear in the capsule, including the “1 more notification” summary.\n" +
        "\u2022 Dismissing a capsule notification stays at the same place in the list: the next notification slides in instead of jumping back to the beginning.\n" +
        "\u2022 The capsule call timer now aligns exactly with the +N count beside it.\n" +
        "\u2022 The taskbar app submenu closes easily: tap outside, Back, or swipe it toward the dock edge and it closes with the bar, no lingering handle.\n" +
        "\u2022 Only one widget edit panel at a time: opening one closes the other instead of stacking, and tapping outside closes it.\n" +
        "\u2022 The player X no longer lets the capsule resurrect seconds later while picture-in-picture kept playing. Android still gives no way to close another app’s PiP window directly.",
        "Stabil Alkalmazástár-fejléc, javított kapszula-palacsinta, visszafordítható túlhúzás",
        "\u2022 A Tálcáról nyíló Alkalmazástár minden megnyitáskor ugyanúgy néz ki: teljes „App Library” cím és ugyanannyi kategóriaoszlop, akár van kapszula, akár nincs. A kapszula most palacsintává lapul az Alkalmazástár mellett, ahelyett hogy a fejlécét szorítaná.\n" +
        "\u2022 A más alkalmazások feletti kapszula-palacsinta újra kijön: koppints rá, vagy húzd befelé a szélről a kibontásához.\n" +
        "\u2022 Az Alkalmazástárba való túlhúzás ugyanabban a mozdulatban visszafordítható: ujjad felemelése nélkül húzz vissza a Tálcához, és tovább vissza az elrejtéséhez.\n" +
        "\u2022 A System UI értesítései többé nem jelennek meg a kapszulában, az „1 more notification” összefoglaló sem.\n" +
        "\u2022 Egy kapszula-értesítés elvetése ugyanott marad a listában: a következő értesítés csúszik a helyére, ahelyett hogy az elejére ugrana vissza.\n" +
        "\u2022 A kapszula hívásidőzítője most pontosan a mellette lévő +N számmal egy vonalban van.\n" +
        "\u2022 A Tálca alkalmazás-almenüje könnyen zárul: koppints kívülre, nyomj Visszát, vagy húzd a dokk széle felé, és a Tálcával együtt bezárul, nem marad ott fogantyú.\n" +
        "\u2022 Egyszerre csak egy widget-szerkesztőpanel: az egyik megnyitása bezárja a másikat a halmozódás helyett, a kívülre koppintás pedig bezárja.\n" +
        "\u2022 A lejátszó X-e többé nem engedi, hogy a kapszula másodpercekkel később újra megjelenjen, miközben a kép-a-képben tovább játszott. Az Android továbbra sem ad módot egy másik alkalmazás PiP-ablakának közvetlen bezárására."),
    ChangelogEntry("0.107.0", 113,
        "Capsule back on its side, clean Library slide, player X repeated cancel",
        "\u2022 The expanded capsule hugs its dock side again instead of floating in the middle of the screen: its edge aligns with the minimised capsule.\n" +
        "\u2022 App Library slide cleaned up: the sheet is opaque while it slides (no app text showing through, no lone handle pill), the header no longer squeezes then jumps wider, returning slides out properly, and the dock no longer re-slides when the Library opens or closes.\n" +
        "\u2022 The capsule stays visible and tappable above the taskbar and Library instead of being clipped underneath them.\n" +
        "\u2022 The player X now repeats the shade dismissal after playback pauses/stops, when Android actually honours it, plus semantic stop actions. Android still gives no way to close another app\u2019s PiP window directly: if YouTube keeps a paused PiP after that, only its own X closes it.",
        "Kapszula vissza az oldalára, tiszta Alkalmazástár-csúszás, ismételt lejátszó-X",
        "\u2022 A kibontott kapszula újra a dokk oldalához simul, ahelyett hogy a képernyő közepén lebegne: a széle a minimalizált kapszulához igazodik.\n" +
        "\u2022 Az Alkalmazástár csúszása kitisztítva: a lap átlátszatlan csúszás közben (nem látszik át az alkalmazás szövege, nincs magányos fogantyú), a fejléc nem szorul össze, majd ugrik szélesebbre, a visszatérés rendesen kicsúszik, és a dokk nem csúszik újra, amikor az Alkalmazástár nyílik vagy zárul.\n" +
        "\u2022 A kapszula látható és érinthető marad a Tálca és az Alkalmazástár felett, ahelyett hogy alájuk vágódna.\n" +
        "\u2022 A lejátszó X-e most megismétli az értesítés elvetését a lejátszás szünetelése/leállása után, amikor az Android valóban elfogadja, plusz szemantikus stop műveletek. Az Android továbbra sem ad módot egy másik alkalmazás PiP-ablakának közvetlen bezárására: ha a YouTube ezután is megtart egy szüneteltetett PiP-et, csak a saját X-e zárja be."),
    ChangelogEntry("0.106.0", 112,
        "Taskbar and capsule placement fixed, stronger player close",
        "\u2022 Fixed the squashed bottom taskbar (oval icons, clipped search pill) in the App Library and after returning from it: the taskbar band now includes the navigation inset, so the dock and search pill keep their exact home height and position in every orientation and navigation mode. The Library handle also sits clear of the dock.\n" +
        "\u2022 The expanded capsule now sits at the exact home height over other apps too \u2014 both bubbles, no longer one status bar lower over YouTube.\n" +
        "\u2022 The player X tries harder to close the whole player, including picture-in-picture, using the player\u2019s own close route repeatedly. Android still gives no way to close another app\u2019s PiP directly, so a player ignoring its own close can leave a paused PiP.\n" +
        "\u2022 The side App Library handle is bigger and centred exactly between the screen edge and the category grid.",
        "Tálca- és kapszulahelyzet javítva, erősebb lejátszó-bezárás",
        "\u2022 Javítva az összelapult alsó Tálca (ovális ikonok, levágott keresőpirula) az Alkalmazástárban és az onnan való visszatérés után: a Tálca sávja most tartalmazza a navigációs behúzást, így a dokk és a keresőpirula minden tájolásban és navigációs módban pontosan az otthoni magasságát és helyzetét tartja. Az Alkalmazástár fogantyúja is elválik a dokktól.\n" +
        "\u2022 A kibontott kapszula most más alkalmazások felett is pontosan az otthoni magasságban ül \u2014 mindkét buborék, nem egy állapotsávval lejjebb a YouTube felett.\n" +
        "\u2022 A lejátszó X-e erősebben próbálja bezárni az egész lejátszót, a kép-a-képben ablakot is, a lejátszó saját bezárási útvonalával, ismételve. Az Android továbbra sem ad módot egy másik alkalmazás PiP-ablakának közvetlen bezárására, így a saját bezárását figyelmen kívül hagyó lejátszó szüneteltetett PiP-et hagyhat.\n" +
        "\u2022 Az oldalsó Alkalmazástár-fogantyú nagyobb, és pontosan a képernyő széle és a kategóriarács között középen ül."),
    ChangelogEntry("0.105.0", 111,
        "Capsule two bubbles, readable Library, working X and handle",
        "\u2022 The expanded capsule now separates live actions from normal notifications into two bubbles \u2014 live on top, normal below \u2014 each with its own card, dots, X and swipe group.\n" +
        "\u2022 Capsule numbers fixed properly: the +N is back to its exact centred rendering and the call timer is aligned to it. The minimised capsule widens for an hour-long timer and count badges, so +N never wraps onto two lines.\n" +
        "\u2022 The capsule no longer pancakes by itself on the home screen: it stays as the minimised bubble at home, and only pancakes over other apps and the Library, on swipe-out, or after 3 seconds for a call over an app. Expanded bubbles also stay clear of the dock.\n" +
        "\u2022 The taskbar App Library is readable over other apps: its background fades in gradually as it slides open (the taskbar alone is still an exact dock copy with no extra background), and the X and retract handle work \u2014 the full-screen taskbar window was eating their taps.\n" +
        "\u2022 Opening the Library by swipe needs a deliberate continued swipe, so stopping at the taskbar is easy again. Back hides the taskbar, and the Library retract handle moved clear of the header and capsule.\n" +
        "\u2022 Suggested widget labels fit at every size and orientation, including the bottom row on the outer screen.",
        "Kapszula két buborékban, olvasható Alkalmazástár, működő X és fogantyú",
        "\u2022 A kibontott kapszula most két buborékba választja az élő tevékenységeket és a normál értesítéseket \u2014 élő felül, normál alul \u2014, mindegyik saját kártyával, pontokkal, X-szel és húzócsoporttal.\n" +
        "\u2022 A kapszula számai rendesen javítva: a +N visszakerült pontos középre igazított formájába, és a hívásidőzítő ehhez igazodik. A minimalizált kapszula kiszélesedik az órás időzítőhöz és a darabszám-jelvényekhez, így a +N sosem törik két sorba.\n" +
        "\u2022 A kapszula nem lapul többé magától palacsintává az otthoni képernyőn: otthon minimalizált buborék marad, és csak más alkalmazások és az Alkalmazástár felett, kihúzásra, vagy hívásnál alkalmazás felett 3 másodperc után lapul el. A kibontott buborékok a dokkot is elkerülik.\n" +
        "\u2022 A Tálcáról nyíló Alkalmazástár olvasható más alkalmazások felett: a háttere fokozatosan úszik be, ahogy kinyílik (a Tálca önmagában továbbra is pontos dokk-másolat extra háttér nélkül), és az X meg a visszahúzó fogantyú működik \u2014 a teljes képernyős Tálca-ablak ette meg az érintéseiket.\n" +
        "\u2022 Az Alkalmazástár húzással nyitásához szándékos továbbhúzás kell, így könnyű újra megállni a Tálcánál. A Vissza elrejti a Tálcát, az Alkalmazástár visszahúzó fogantyúja pedig elkerült a fejléc és a kapszula útjából.\n" +
        "\u2022 Az Ajánlott widget feliratai minden méretben és tájolásban elférnek, a külső képernyő alsó sorában is."),
    ChangelogEntry("0.104.0", 110,
        "Library matches home, one-swipe Library, call capsule pancakes",
        "\u2022 The taskbar App Library now looks exactly like the home Library \u2014 your wallpaper with the theme scrim behind it, not a solid navy slab \u2014 and the duplicate search buttons inside it are gone: the taskbar's search buttons beside it are the search entry.\n" +
        "\u2022 The Library back handle works: tap it or swipe it toward the taskbar to return. One gesture now owns the handle (two competing detectors left it dead), with a wider touch strip further from the screen edge.\n" +
        "\u2022 One continuous swipe: swipe in from the taskbar handle and keep going past the dock, and the App Library opens straight away in the same gesture. A tap still just summons the taskbar.\n" +
        "\u2022 An ongoing call now pancakes after 3 seconds like other live activities, on the home screen and over other apps: minimised bubble with the timer for 3s, then the edge pancake; tap it for the bubble again. A ringing call still stays full.\n" +
        "\u2022 The widget Configure button only shows when the widget really has its own settings screen \u2014 it no longer shows dormant on the built-in Clock.\n" +
        "\u2022 The Suggested widget drags directly in page edit like every other widget, instead of opening its edit panel. Dropping an icon on the centre of another icon creates a folder again: the centre is the folder target (the icon stays put to aim at), nearer the cell edge still pushes/swaps.",
        "Az Alkalmazástár illik az otthonhoz, egy húzás az Alkalmazástárhoz, híváskapszula-palacsinta",
        "\u2022 A Tálcáról nyíló Alkalmazástár most pontosan úgy néz ki, mint az otthoni Alkalmazástár \u2014 a háttérképed a téma fátylával mögötte, nem tömör sötétkék lap \u2014, és a benne lévő duplikált keresőgombok eltűntek: a mellette lévő Tálca-keresőgombok a keresési belépő.\n" +
        "\u2022 Az Alkalmazástár vissza-fogantyúja működik: érintsd meg, vagy húzd a Tálca felé a visszatéréshez. Most egy gesztus birtokolja a fogantyút (két versengő érzékelő halottá tette), szélesebb érintési csíkkal, távolabb a képernyő szélétől.\n" +
        "\u2022 Egy folyamatos húzás: húzz be a Tálca fogantyújáról, és folytasd a dokkon túl, és az Alkalmazástár azonnal megnyílik ugyanabban a gesztusban. Az érintés továbbra is csak a Tálcát hívja elő.\n" +
        "\u2022 A folyamatban lévő hívás most 3 másodperc után palacsintává lapul, mint a többi élő tevékenység, az otthoni képernyőn és más alkalmazások felett is: minimalizált buborék az időzítővel 3 másodpercig, aztán a szélső palacsinta; érintsd meg a buborékért újra. A csörgő hívás továbbra is teljes marad.\n" +
        "\u2022 A widget Beállítás gombja csak akkor jelenik meg, ha a widgetnek valóban van saját beállításképernyője \u2014 nem jelenik meg többé tétlenül a beépített Órán.\n" +
        "\u2022 Az Ajánlott widget közvetlenül húzható oldalszerkesztésben, mint minden más widget, ahelyett hogy a szerkesztőpaneljét nyitná meg. Egy ikon másik ikon közepére ejtése újra mappát hoz létre: a közép a mappa célpontja (az ikon helyben marad, hogy célozhass rá), a cella széléhez közelebb továbbra is tol/cserél."),
    ChangelogEntry("0.103.0", 109,
        "Library beside the taskbar, push preview, capsule anchor rebuilt",
        "\u2022 The App Library now opens BESIDE the taskbar, which stays visible and usable next to it, sliding in cleanly from the taskbar side (closing mirrors it). The handle is a floating pill fully clear of the dock frame, and the X sits in the Library header right of Edit/Sort instead of covering content. Back or the opposite handle returns to the taskbar; X closes everything.\n" +
        "\u2022 Fixed the Suggested widget vanishing while dragging: remove was armed by any upward drag of 260px, so an ordinary move to a higher row deleted it. Remove is now only the fixed pill at the top of the screen \u2014 releasing anywhere on the page places the widget, and a blocked drop returns it home. The page also no longer peeks Discover while you drag in edit.\n" +
        "\u2022 Push dragging shows a live preview: pushed icons, widgets and the clock glide to where they will land before you drop, widgets can push widgets, and a pushed object can take the space you just vacated.\n" +
        "\u2022 Capsule placement rebuilt on one shared anchor: home records the capsule top in physical pixels and the overlay uses that exact pixel for every capsule type, so it sits in the home position over other apps.\n" +
        "\u2022 The player X now also sends the player's own dismiss route and a media-stop key, so picture-in-picture should end with playback. Android gives no way to close another app's PiP window directly, so a player that ignores every stop route can still leave a paused PiP.\n" +
        "\u2022 The taskbar handle no longer blocks app buttons: its touch area is only the handle strip itself (the bottom handle was covering Messenger's message field), and it simply appears/disappears with the keyboard instead of sliding. Handles and the capsule pancake follow the system light/dark scheme.\n" +
        "\u2022 Switching to a layout that is not set up yet (side/bottom dock, book/fullscreen) now inherits your icons, folders, widgets and clock from the populated layout, as close to their original positions as possible, adding a page if needed \u2014 both ways, nothing lost.\n" +
        "\u2022 Category tiles with only one or two apps no longer show a black empty preview slot \u2014 empty slots are invisible.\n" +
        "\u2022 The capsule now contains every notification visible in the shade, including low-importance ones like Amazon dispatch updates and group summaries with no children; only minimised/silent system entries stay out. Swiping the capsule out now just pancakes it \u2014 it never dismisses; the X still dismisses.\n" +
        "\u2022 Widgets with their own settings now have a Configure button in the widget edit panel. The clock glance refreshes the next alarm as soon as it changes, so a newly set alarm shows straight away.\n" +
        "\u2022 Widget size options now scale with grid density, so the same physical widget sizes stay reachable on denser grids. Changing the grid now rescales widgets to keep their physical size instead of leaving broken narrow tiles, the widget edit panel and page-edit toolbar no longer clip on narrow screens, and a narrow minimised capsule centres on the dock.",
        "Alkalmazástár a Tálca mellett, eltolási előnézet, új kapszula-horgony",
        "\u2022 Az Alkalmazástár most a Tálca MELLETT nyílik meg, a Tálca látható és használható marad mellette, az Alkalmazástár tisztán csúszik be a Tálca oldaláról (a zárás ennek tükre). A fogantyú lebegő pirula, teljesen elválva a dokk keretétől, az X pedig az Alkalmazástár fejlécében ül, a Szerkesztés/Rendezés jobb oldalán, nem takar tartalmat. A Vissza vagy a szemközti fogantyú visszavisz a Tálcára; az X mindent bezár.\n" +
        "\u2022 Javítva az Ajánlott widget eltűnése húzás közben: az eltávolítás bármilyen 260px-os felfelé húzásra élesedett, így egy sima mozgatás magasabb sorba törölte. Az eltávolítás most csak a képernyő tetején lévő rögzített pirula \u2014 az oldalon bárhol elengedve a widget lekerül, blokkolt ejtésnél pedig hazatér. Az oldal szerkesztésben húzás közben sem kukkant már a Felfedezésre.\n" +
        "\u2022 Az eltolásos húzás élő előnézetet mutat: az eltolt ikonok, widgetek és az óra odacsúsznak, ahova landolni fognak, még elengedés előtt; widget widgetet is tolhat, és az eltolt elem elfoglalhatja a felszabadított helyedet.\n" +
        "\u2022 A kapszula elhelyezése egyetlen közös horgonyra épül újra: az otthoni képernyő fizikai pixelben rögzíti a kapszula tetejét, és a réteg minden kapszula-típusnál pontosan azt a pixelt használja, így más alkalmazások felett is az otthoni pozícióban ül.\n" +
        "\u2022 A lejátszó X gombja most a lejátszó saját bezárási útvonalát és egy média-stop billentyűt is elküld, így a kép-a-képben ablaknak a lejátszással együtt kell véget érnie. Az Android nem ad módot másik alkalmazás PiP ablakának közvetlen bezárására, így amelyik lejátszó minden stop útvonalat figyelmen kívül hagy, szüneteltetett PiP-t hagyhat hátra.\n" +
        "\u2022 A Tálca fogantyúja nem blokkolja többé az alkalmazások gombjait: az érintési területe csak maga a fogantyúcsík (az alsó fogantyú a Messenger üzenetmezőjét takarta), és a billentyűzettel egyszerűen megjelenik/eltűnik csúszás helyett. A fogantyúk és a kapszula-palacsinta követik a rendszer világos/sötét sémáját.\n" +
        "\u2022 A még be nem állított elrendezésre váltás (oldalsó/alsó dokk, könyv/teljes képernyő) most örökli az ikonjaidat, mappáidat, widgetjeidet és az órát a feltöltött elrendezésből, a lehető legközelebb az eredeti pozíciójukhoz, szükség esetén új oldallal \u2014 mindkét irányban, semmi nem vész el.\n" +
        "\u2022 Az egy-két alkalmazásos kategória-csempék nem mutatnak többé fekete üres előnézeti helyet \u2014 az üres helyek láthatatlanok.\n" +
        "\u2022 A kapszula most minden, az értesítési sávban látható értesítést tartalmaz, az alacsony fontosságúakat is, például az Amazon kiszállítási frissítéseit és a gyermek nélküli csoport-összefoglalókat; csak a minimalizált/néma rendszerbejegyzések maradnak ki. A kapszula kihúzása most csak palacsintává lapítja \u2014 sosem utasít el; az X továbbra is elutasít.\n" +
        "\u2022 A saját beállításokkal rendelkező widgetek mostantól Beállítás gombot kapnak a widget-szerkesztő panelen. Az óra gyorsinfója azonnal frissíti a következő ébresztőt, amint megváltozik, így az újonnan beállított ébresztő rögtön megjelenik.\n" +
        "\u2022 A widget-méretopciók mostantól a rács sűrűségével skálázódnak, így ugyanazok a fizikai widgetméretek sűrűbb rácsokon is elérhetők maradnak. A rács módosítása most átméretezi a widgeteket a fizikai méret megőrzéséhez ahelyett, hogy törött keskeny csempéket hagyna, a widget-szerkesztő panel és az oldalszerkesztő eszköztár nem vágódik le keskeny képernyőkön, és a keskeny minimalizált kapszula a dokk közepére igazodik."),
    ChangelogEntry("0.102.0", 108,
        "Push-to-make-room dragging, taskbar Library handle, squircle widgets",
        "\u2022 Dragging a widget or the clock onto icons in page edit now pushes each blocking icon to the nearest free cell on the same page, instead of refusing the drop. Dropping an icon onto a widget pushes that widget to the nearest free space that fits it. Only the objects you actually push move — nothing else reflows — and if there is nowhere for a pushed object to go, the drop still cancels home as before.\n" +
        "\u2022 Icons now line up with widgets of the same vertical span: icon rows carry the same top inset as a widget footprint, so two icon rows sit exactly beside a two-row widget.\n" +
        "\u2022 The capsule pancake's invisible touch window shrank from 44x60dp to 24x48dp at the screen edge (hidden is now 1x1 non-touchable), so it no longer eats taps meant for app buttons underneath like GitHub's top-right menu.\n" +
        "\u2022 The taskbar has a visible handle on its inner edge: tap it or swipe it inward to open the App Library over what you are doing. The Library's return handle is bigger, fully in bounds, and excluded from the system back gesture; Back there returns to the taskbar and the X closes completely. Icon taps, long-press menus and drag-to-split are untouched.\n" +
        "\u2022 The expanded player capsule over other apps now anchors to the exact home position on the same screen and orientation, instead of a position recorded on another surface.\n" +
        "\u2022 The X on the player capsule now closes the whole player — playback stops and the player notification is dismissed — not just pause.\n" +
        "\u2022 App shortcuts in the taskbar submenu are separated from the Open/Split/Pop-up buttons.\n" +
        "\u2022 Every widget now uses the squircle outline — the Corners option from v101 is gone, and existing widgets take the shape automatically.\n" +
        "\u2022 Dragging a widget dismisses its edit panel for every widget, built-in Suggested included, so the drag ghost is clean like a native widget's. The panel also clamps beside the effective dock.\n" +
        "\u2022 Adding a widget picks the largest offered size that fits the current page before using a new page: Suggested lands 3x2 on a page where only 3x2 fits, instead of 4x2 on a new page. Native widgets do the same within their provider's sizes.\n",
        "Eltolásos húzás, Tálca Alkalmazástár-fogantyú, squircle widgetek",
        "\u2022 Ha lap szerkesztésben widgetet vagy az órát ikonokra húzod, az most minden útban lévő ikont a legközelebbi szabad cellára tol ugyanazon az oldalon, ahelyett hogy elutasítaná. Ha ikont húzol widgetre, az a widgetet tolja a legközelebbi, neki megfelelő szabad helyre. Csak azok az elemek mozdulnak, amelyeket ténylegesen eltolsz — semmi más nem rendeződik át —, és ha nincs hova tolni, a húzás továbbra is visszavonul, mint eddig.\n" +
        "\u2022 Az ikonok most egy vonalban vannak az azonos függőleges méretű widgetekkel: az ikonsorok ugyanazt a felső behúzást kapják, mint a widget, így két ikonsor pontosan egy kétsoros widget mellett ül.\n" +
        "\u2022 A Tálcának látható fogantyúja van a belső szélén: koppints rá, vagy húzd befelé az Alkalmazástár megnyitásához az aktuális alkalmazás felett. Az Alkalmazástár vissza-fogantyúja nagyobb, teljesen képernyőn belül van, és ki van zárva a rendszer vissza-gesztusából; a Vissza ott a Tálcára visz, az X teljesen bezár. Az ikon koppintása, hosszú nyomás menüje és a húzás osztott képernyőre változatlan.\n" +
        "\u2022 A kibontott lejátszó-kapszula más alkalmazások felett most pontosan az otthoni pozícióhoz igazodik ugyanazon a képernyőn és tájolásban, nem egy másik felületen rögzített pozícióhoz.\n" +
        "\u2022 A lejátszó-kapszula X gombja most az egész lejátszót bezárja — a lejátszás leáll és a lejátszó értesítése eltűnik —, nem csak szüneteltet.\n" +
        "\u2022 A Tálca almenüjében az alkalmazás-parancsikonok el vannak választva a Megnyitás/Osztott/Ugró ablak gomboktól.\n" +
        "\u2022 Minden widget most a squircle körvonalat használja — a v101 Sarkok opciója megszűnt, a meglévő widgetek automatikusan felveszik a formát.\n" +
        "\u2022 A widget húzása minden widgetnél eltünteti a szerkesztő panelt, a beépített Ajánlottat is beleértve, így a húzási szellemkép tiszta, mint egy natív widgeté. A panel a tényleges dokk mellé is igazodik.\n" +
        "\u2022 Widget hozzáadásakor a legnagyobb felkínált méret kerül az aktuális oldalra, amely elfér, mielőtt új oldal nyílna: az Ajánlott 3x2-ben landol ott, ahol csak 3x2 fér el, nem 4x2-ben új oldalon. A natív widgetek ugyanezt teszik a szolgáltató méretein belül.\n"),
    ChangelogEntry("0.101.0", 107,
        "Suggested apps widget, squircle corners, empty pages disappear",
        "\u2022 New built-in widget: Suggested apps, first in the widget picker. It shows the same habit-ranked suggestions as the App Library, tap to open, and it resizes, scales, drags and takes squircle corners like any widget.\n" +
        "\u2022 Square widgets can now be forced into the squircle shape you see in page edit: tap the widget in page edit, then Corners \u2192 Squircle. It is off by default and per widget, so nothing changes until you choose it; Original puts the provider's own corners back.\n" +
        "\u2022 Pages left empty now disappear when you close page edit \u2014 Done, tapping outside, or Back. A page with the clock on it counts as occupied, at least one page always stays, and you land on the nearest remaining page.\n" +
        "\u2022 The capsule no longer flies in a curve when it closes: it morphs straight back to the bubble in one smooth motion.",
        "Squircle widget sarkok, az \u00fcres oldalak elt\u0171nnek",
        "\u2022 \u00daj be\u00e9p\u00edtett widget: Aj\u00e1nlott alkalmaz\u00e1sok, els\u0151 a widgetv\u00e1laszt\u00f3ban. Ugyanazokat a szok\u00e1s alapj\u00e1n rangsorolt aj\u00e1nl\u00e1sokat mutatja, mint az Alkalmaz\u00e1st\u00e1r, koppint\u00e1sra megnyitja, \u00e9s m\u00e9retezhet\u0151, nagy\u00edthat\u00f3, h\u00fazhat\u00f3 \u00e9s squircle sarkokat is kap, mint b\u00e1rmely widget.\n" +
        "\u2022 A n\u00e9gyzetes widgetek most a lap szerkeszt\u00e9s\u00e9ben l\u00e1that\u00f3 squircle form\u00e1ba k\u00e9nyszer\u00edthet\u0151k: koppints a widgetre lap szerkeszt\u00e9sben, majd Sarkok \u2192 Squircle. Alapb\u00f3l kikapcsolva, widgetenk\u00e9nt \u00e1ll\u00edthat\u00f3, \u00edgy semmi sem v\u00e1ltozik, am\u00edg nem v\u00e1lasztod; az Eredeti visszaadja a szolg\u00e1ltat\u00f3 saj\u00e1t sarkait.\n" +
        "\u2022 Az \u00fcresen hagyott oldalak most elt\u0171nnek, amikor bez\u00e1rod a lap szerkeszt\u00e9s\u00e9t \u2014 K\u00e9sz, koppint\u00e1s k\u00edv\u00fclre, vagy Vissza. Az az oldal, amelyen az \u00f3ra van, foglaltak sz\u00e1m\u00edt, legal\u00e1bb egy oldal mindig marad, \u00e9s a legk\u00f6zelebbi megmaradt oldalra ker\u00fclsz.\n" +
        "\u2022 A kapszula bez\u00e1r\u00e1skor m\u00e1r nem rep\u00fcl \u00edvben: egyetlen sima mozdulattal alakul vissza a bubor\u00e9kk\u00e1."),
    ChangelogEntry("0.100.0", 106,
        "Taskbar seam removed, search buttons open search, divider restored",
        "\u2022 The light line through the taskbar was vertical, not the pinned/recents divider \u2014 sorry, the divider is back exactly as it was.\n" +
        "\u2022 Measured from your screenshot, the seam was a translucent dark column down the middle of the bar, above the icons. The edge-handle window now goes fully invisible while the bar is shown, the bar no longer casts a shadow through its translucent surface, and the slide layer is dropped once the bar settles \u2014 so the taskbar surface is uniform over light apps like Amazon.\n" +
        "\u2022 The taskbar search buttons now open the search bar directly \u2014 device search or your chosen provider, separate or fused, side or bottom \u2014 over the app you are in, instead of just jumping home. Dismissing search returns you to that app.",
        "A T\u00e1lca varrata elt\u00e1vol\u00edtva, az elv\u00e1laszt\u00f3 vissza\u00e1ll\u00edtva",
        "\u2022 A T\u00e1lc\u00e1n \u00e1tfut\u00f3 vil\u00e1gos vonal f\u00fcgg\u0151leges volt, nem a r\u00f6gz\u00edtett/legut\u00f3bbi elv\u00e1laszt\u00f3 \u2014 eln\u00e9z\u00e9st, az elv\u00e1laszt\u00f3 vissza\u00e1llt pontosan úgy, ahogy volt.\n" +
        "\u2022 A k\u00e9perny\u0151k\u00e9pedr\u0151l m\u00e9rve a varrat egy \u00e1ttetsz\u0151 s\u00f6t\u00e9t oszlop volt a s\u00e1v k\u00f6zep\u00e9n, az ikonok felett. A sz\u00e9ls\u0151 foganty\u00fa ablaka most teljesen l\u00e1thatatlan, am\u00edg a s\u00e1v l\u00e1that\u00f3, a s\u00e1v m\u00e1r nem vet \u00e1rny\u00e9kot az \u00e1ttetsz\u0151 fel\u00fclet\u00e9n kereszt\u00fcl, \u00e9s a cs\u00fasz\u00f3 r\u00e9teg elt\u0171nik, amint a s\u00e1v meg\u00e1ll \u2014 \u00edgy a T\u00e1lca fel\u00fclete egys\u00e9ges a vil\u00e1gos alkalmaz\u00e1sok, p\u00e9ld\u00e1ul az Amazon felett.\n" +
        "\u2022 A T\u00e1lca keres\u0151gombjai most k\u00f6zvetlen\u00fcl megnyitj\u00e1k a keres\u0151s\u00e1vot \u2014 eszk\u00f6zkeres\u00e9st vagy a v\u00e1lasztott szolg\u00e1ltat\u00f3t, k\u00fcl\u00f6n vagy beolvasztva, oldalt vagy alul \u2014 az aktu\u00e1lis alkalmaz\u00e1s felett, ahelyett hogy csak hazugrana. A keres\u00e9s bez\u00e1r\u00e1sa visszavisz abba az alkalmaz\u00e1sba."),
    ChangelogEntry("0.99.0", 105,
        "Capsule anchored to its home position, divider softened",
        "\u2022 Sorry \u2014 the expanded capsule over other apps still sat lower than on the home screen. The earlier fixes guessed the status-bar height: on the home screen that inset reads zero, while over apps Boo(k) added the system status-bar height on top, pushing the card down by exactly that much.\n" +
        "\u2022 Boo(k) now records the capsule's exact top position on the home screen for each screen size and anchors the over-apps capsule to it \u2014 expanded, minimised and pancake alike. Visit home once after updating and it matches from then on.\n" +
        "\u2022 The light line in the middle of the taskbar was the divider between your pinned apps and recent apps, glowing over light apps. It is much softer now, in the dock and taskbar alike.",
        "A kapszula a kezd\u0151k\u00e9perny\u0151s hely\u00e9hez r\u00f6gz\u00edtve, l\u00e1gyabb elv\u00e1laszt\u00f3",
        "\u2022 Eln\u00e9z\u00e9st \u2014 a kibontott kapszula m\u00e1s alkalmaz\u00e1sok felett m\u00e9g mindig lejjebb \u00fclt, mint a kezd\u0151k\u00e9perny\u0151n. A kor\u00e1bbi jav\u00edt\u00e1sok az \u00e1llapots\u00e1v magass\u00e1g\u00e1t tal\u00e1lgatt\u00e1k: a kezd\u0151k\u00e9perny\u0151n ez nulla, m\u00e1s alkalmaz\u00e1sok felett viszont a Boo(k) hozz\u00e1adta a rendszer \u00e1llapots\u00e1v-magass\u00e1g\u00e1t, pontosan ennyivel tolva le a k\u00e1rty\u00e1t.\n" +
        "\u2022 A Boo(k) most r\u00f6gz\u00edti a kapszula pontos fels\u0151 poz\u00edci\u00f3j\u00e1t a kezd\u0151k\u00e9perny\u0151n minden k\u00e9perny\u0151m\u00e9rethez, \u00e9s ehhez r\u00f6gz\u00edti az alkalmaz\u00e1sok feletti kapszul\u00e1t \u2014 kibontva, minimaliz\u00e1lva \u00e9s palacsintak\u00e9nt egyar\u00e1nt. Friss\u00edt\u00e9s ut\u00e1n egyszer l\u00e1togass el a kezd\u0151k\u00e9perny\u0151re, \u00e9s onnant\u00f3l egyezik.\n" +
        "\u2022 A T\u00e1lca k\u00f6zep\u00e9n l\u00e1that\u00f3 vil\u00e1gos vonal a r\u00f6gz\u00edtett \u00e9s a legut\u00f3bbi alkalmaz\u00e1sok k\u00f6z\u00f6tti elv\u00e1laszt\u00f3 volt, amely vil\u00e1gos alkalmaz\u00e1sok felett f\u00e9nylett. Most sokkal l\u00e1gyabb, a dokkol\u00f3ban \u00e9s a T\u00e1lc\u00e1ban egyar\u00e1nt."),
    ChangelogEntry("0.98.0", 104,
        "Taskbar slides cleanly in and out",
        "\u2022 The taskbar closing animation looked silly: instead of sliding back to its edge, the bar squashed against it, icons narrowing as it went. Opening did the same in reverse.\n" +
        "\u2022 One overlay window was being resized between the slim edge handle and the full-screen bar on every open and close, and Android animates that resize by scaling the window's surface. The handle and the bar now live in separate windows that never resize, so the bar simply slides in from its edge and back out the same way \u2014 side and bottom alike.",
        "A Tálca tisztán csúszik be és ki",
        "\u2022 A Tálca záró animációja furcsán nézett ki: ahelyett, hogy visszacsúszott volna a széléhez, összenyomódott ellene, az ikonok közben keskenyedtek. Nyitáskor ugyanez történt fordítva.\n" +
        "\u2022 Egyetlen átfedő ablak mérete változott a vékony szélső fogantyú és a teljes képernyős sáv között minden nyitáskor és záráskor, az Android pedig ezt a méretváltozást az ablak felületének skálázásával animálja. A fogantyú és a sáv most külön ablakokban él, amelyek sosem változnak méretet, így a sáv egyszerűen becsúszik a széléről és ugyanúgy kicsúszik \u2014 oldalt és alul egyaránt."),
    ChangelogEntry("0.97.0", 103,
        "Expanded capsule really sits where it sits at home",
        "\u2022 v96 moved the expanded capsule's top offset inside the overlay window, but over other apps it still sat one status bar lower than on the home screen. The overlay window itself was being pushed below the status bar by Android, so the status bar was counted twice.\n" +
        "\u2022 The capsule window now uses physical screen coordinates (the same fix the taskbar got in v79), so the expanded card lands on exactly the home pixels over other apps, and the minimised bubble and pancake line up with home too.",
        "A kibontott kapszula tényleg ott ül, ahol otthon",
        "\u2022 A v96 a kibontott kapszula felső eltolását az átfedő ablakon belülre tette, de más alkalmazások felett még mindig egy állapotsávval lejjebb ült, mint a kezdőképernyőn. Maga az átfedő ablak is az állapotsáv alá tolódott az Android által, így az állapotsáv kétszer számított.\n" +
        "\u2022 A kapszula ablaka most fizikai képernyőkoordinátákat használ (ugyanaz a javítás, amit a Tálca kapott a v79-ben), így a kibontott kártya pontosan a kezdőképernyős pixelekre kerül más alkalmazások felett, és a minimalizált buborék és a palacsinta is egy vonalban van az otthonival."),
    ChangelogEntry("0.96.0", 102,
        "Expanded capsule sits where it sits at home",
        "\u2022 The expanded Live Capsule over other apps sat higher and tighter into the top corner than on the home screen. Expanding grows the overlay window full-screen (so tapping outside retracts it), and Android would not let a full-screen window keep its top offset, so the card jumped up against the top edge.\n" +
        "\u2022 The home-screen offset now lives inside that window instead, so the expanded card lands in exactly the home position \u2014 same top, same dock-side edge inset \u2014 over other apps and in the App Library, on every screen and orientation. Minimised and pancake placement are unchanged.",
        "A kibontott kapszula ott ül, ahol otthon",
        "\u2022 A kibontott Élő Kapszula más alkalmazások felett magasabban és szorosabban ült a felső sarokban, mint a kezdőképernyőn. Kibontáskor az átfedő ablak teljes képernyőssé nő (hogy a kívülre koppintás visszahúzza), és az Android nem engedte, hogy egy teljes képernyős ablak megtartsa a felső eltolását, így a kártya felugrott a felső széléhez.\n" +
        "\u2022 A kezdőképernyős eltolás most az ablakon belül él, így a kibontott kártya pontosan a kezdőképernyős helyre kerül \u2014 ugyanaz a tető, ugyanaz a dokkolóoldali szélbehúzás \u2014 más alkalmazások felett és az Alkalmazáskönyvtárban, minden képernyőn és tájolásban. A minimalizált és palacsinta elhelyezés változatlan."),
    ChangelogEntry("0.95.0", 101,
        "Taskbar follows the dock on inner portrait",
        "\u2022 On the inner screen in portrait the dock always sits at the bottom, but the taskbar still came from the side \u2014 it was reading your chosen dock position instead of the dock's actual position on that screen.\n" +
        "\u2022 Now the taskbar handle, slide-in direction and summoned bar follow the real dock on every surface: bottom on inner portrait, your chosen side (or bottom) on the outer screen and inner landscape, updating live when you fold, unfold or rotate. Settings and the showcase explain the trigger for the screen you are on.",
        "A Tálca követi a dokkolót belső álló módban",
        "\u2022 A belső képernyőn álló módban a dokkoló mindig alul van, de a Tálca mégis oldalról jött \u2014 a választott dokkolópozíciót olvasta a dokkoló tényleges helye helyett azon a képernyőn.\n" +
        "\u2022 Most a Tálca fogantyúja, becsúszási iránya és előhívott sávja minden felületen a valódi dokkolót követi: alul belső álló módban, a választott oldalon (vagy alul) a külső képernyőn és belső fekvő módban, összecsukáskor, kinyitáskor vagy forgatáskor azonnal frissülve. A Beállítások és a bemutató annak a képernyőnek a kiváltóját magyarázza, amelyen vagy."),
    ChangelogEntry("0.94.0", 100,
        "Dock recents match your actual recent apps",
        "\u2022 Dock recents were not matching the system recents: the list was cut to 10 apps before pinned and non-launchable apps were filtered out, apps that were only smart-fill candidates (never actually shown) were blocked from recents, and old launches from inside Boo(k) could fill the slots ahead of apps you had just used.\n" +
        "\u2022 Now recents merge Android usage history with Boo(k) launches by real time, filter first and cap after, and only pinned apps are excluded up front \u2014 a shown suggested app is still skipped for the next recent, so there are still no duplicates. The taskbar copy follows.\n" +
        "\u2022 Without Usage Access, Android does not let Boo(k) see apps opened elsewhere, so recents can only show apps launched from Boo(k) \u2014 grant Usage Access in Settings for recents that match the system.",
        "A dokkoló legutóbbi alkalmazásai egyeznek a tényleges legutóbbiakkal",
        "\u2022 A dokkoló legutóbbi alkalmazásai nem egyeztek a rendszer legutóbbi alkalmazásaival: a lista 10 alkalmazásra vágódott, mielőtt a rögzített és nem indítható alkalmazások kiszűrődtek volna, a csak okos kitöltési jelölt (ténylegesen meg nem jelenített) alkalmazások ki voltak zárva a legutóbbiak közül, és a Boo(k)-ból indított régi alkalmazások tölthették ki a helyeket a frissen használtak előtt.\n" +
        "\u2022 Most a legutóbbiak az Android használati előzményeit és a Boo(k) indításait valós idő szerint egyesítik, előbb szűrnek és utána vágnak, és csak a rögzített alkalmazások záródnak ki előre \u2014 a megjelenített javasolt alkalmazás továbbra is kimarad a következő legutóbbi javára, így továbbra sincs duplikátum. A Tálca másolata ugyanezt követi.\n" +
        "\u2022 Használati hozzáférés nélkül az Android nem engedi, hogy a Boo(k) lássa a máshol megnyitott alkalmazásokat, így a legutóbbiak csak a Boo(k)-ból indítottakat mutathatják \u2014 a rendszerrel egyező legutóbbiakhoz engedélyezd a Használati hozzáférést a Beállításokban."),
    ChangelogEntry("0.93.0", 99,
        "No duplicate apps in the dock, uninstall fixed",
        "\u2022 An app now appears in the dock only once, whatever the reason: pinned apps are never also suggested or shown as recent, and a suggested app never also shows as recent.\n" +
        "\u2022 Long-press Uninstall works again: it was missing the Android permission the system uninstall screen requires, so tapping it silently did nothing. System apps open App info instead, where Android offers what it allows.\n" +
        "\u2022 Dock recents refresh every time you come home and when the taskbar is summoned, instead of showing a cached list for up to a minute.\n" +
        "\u2022 When a duplicate is skipped, the next app on that list takes the slot instead of leaving it empty. Apps inside a pinned folder count as pinned. The taskbar copy follows the same rule.",
        "Nincs duplikált alkalmazás a dokkolóban, eltávolítás javítva",
        "\u2022 Egy alkalmazás most már csak egyszer jelenik meg a dokkolóban, bármi is az oka: a rögzített alkalmazások sosem jelennek meg javasoltként vagy legutóbbiként is, és egy javasolt alkalmazás sem jelenik meg legutóbbiként is.\n" +
        "\u2022 A hosszú nyomásos Eltávolítás újra működik: hiányzott az Android-engedély, amelyet a rendszer eltávolító képernyője megkövetel, így a koppintás csendben nem csinált semmit. A rendszeralkalmazások ehelyett az Alkalmazásinfót nyitják meg, ahol az Android felkínálja, amit enged.\n" +
        "\u2022 A dokkoló legutóbbi alkalmazásai minden hazatéréskor és a Tálca előhívásakor frissülnek, ahelyett hogy akár egy percig gyorsítótárazott listát mutatnának.\n" +
        "\u2022 Amikor egy duplikátum kimarad, a lista következő alkalmazása veszi át a helyet, ahelyett hogy üresen maradna. A rögzített mappában lévő alkalmazások rögzítettnek számítanak. A Tálca másolata ugyanezt a szabályt követi."),
    ChangelogEntry("0.92.0", 98,
        "Nested cards stand out from their frame",
        "\u2022 Customise dock apps and Reset dock no longer blend into the card around them: clickable cards inside a settings section now sit on a distinct surface with a clearer border and proper spacing from the outer frame.\n" +
        "\u2022 Same treatment for the other nested choice cards (dock position, search buttons, themes, segmented controls), so every tappable card reads as its own button.",
        "A beágyazott kártyák elválnak a keretüktől",
        "\u2022 A Dokkalkalmazások testreszabása és a Dokkoló visszaállítása már nem olvad bele a körülöttük lévő kártyába: a beállítási szakaszon belüli kattintható kártyák most külön felületen ülnek, határozottabb kerettel és megfelelő távolsággal a külső kerettől.\n" +
        "\u2022 Ugyanez vonatkozik a többi beágyazott választókártyára is (dokkoló pozíciója, keresőgombok, témák, szegmentált vezérlők), így minden koppintható kártya saját gombként olvasható."),
    ChangelogEntry("0.91.0", 97,
        "Button-nav taskbar trigger, dock reset button, keyboard pop-up fix",
        "\u2022 Bottom taskbar with button navigation: the handle now sits just above the navigation buttons, where the swipe can actually engage \u2014 inside the nav bar the system window ate it. Gesture navigation keeps the edge handle and tap.\n" +
        "\u2022 Automatic dock is now just a Reset dock button: it replaces your dock with Boo(k)'s picks once, then it stays put and you customise it like any dock. Existing automatic docks become a fixed list with the same apps. Dock Behaviour settings are expanded by default so the basics are visible.\n" +
        "\u2022 Keyboard hiding pop-up menus in other apps: yes, that was us \u2014 sorry. The taskbar's invisible keyboard watcher asked Android to be the keyboard's target window, which could take keyboard insets from the app you were typing in, so it never resized and its pop-up menus drew behind the keyboard. The watcher is gone; keyboard state is read from window metrics instead, and no Boo(k) window is a keyboard target. The trigger still hides while the keyboard is open.",
        "Gombos navigációs Tálca-kiváltó, dokkoló-visszaállítás gomb, billentyűzet felugrómenü-javítás",
        "\u2022 Alsó Tálca gombos navigációval: a fogantyú most közvetlenül a navigációs gombok felett ül, ahol a húzás tényleg működik \u2014 a navigációs sávon belül a rendszerablak elnyelte. Gesztusnavigációnál marad a szélső fogantyú és a koppintás.\n" +
        "\u2022 Az automatikus dokkoló most csak egy Dokkoló visszaállítása gomb: egyszer lecseréli a dokkolódat a Boo(k) választására, aztán marad, és úgy szabhatod testre, mint bármely dokkolót. A meglévő automatikus dokkolók rögzített listává válnak ugyanazokkal az alkalmazásokkal. A Dokkoló viselkedése beállítások alapból kibontva jelennek meg, hogy az alapok láthatók legyenek.\n" +
        "\u2022 A billentyűzet elrejtette a felugró menüket más alkalmazásokban: igen, az mi voltunk \u2014 elnézést. A Tálca láthatatlan billentyűzetfigyelője azt kérte az Androidtól, hogy ő legyen a billentyűzet célablaka, ami elvehette a billentyűzet-betéteket attól az alkalmazástól, amelybe írtál, így az sosem méreteződött át, és a felugró menüi a billentyűzet mögé kerültek. A figyelő megszűnt; a billentyűzet állapota most az ablakmetrikákból olvasódik, és egyetlen Boo(k)-ablak sem billentyűzet-cél. A kiváltó továbbra is elrejtőzik nyitott billentyűzetnél."),
    ChangelogEntry("0.90.0", 96,
        "Taskbar summoning is automatic",
        "\u2022 No more summon selector or swipe-only toggle \u2014 they are gone. Side taskbar: tap the handle or swipe it inwards, both always work.\n" +
        "\u2022 Bottom taskbar follows your navigation: gesture navigation means tap the handle (swiping up stays the system home gesture); button navigation means swipe up from the handle (a tap would sit over the navigation buttons). Switching navigation mode applies live.\n" +
        "\u2022 Settings, the first-enable showcase and the tutorial now explain exactly which trigger your phone uses. Keyboard open still means zero trigger area.",
        "A Tálca előhívása automatikus",
        "\u2022 Nincs több előhívás-választó vagy csak-húzás kapcsoló \u2014 eltűntek. Oldalsó Tálca: koppints a fogantyúra vagy húzd befelé, mindkettő mindig működik.\n" +
        "\u2022 Az alsó Tálca a navigációdat követi: gesztusnavigációnál koppints a fogantyúra (a felfelé húzás marad a rendszer főképernyő-gesztusa); gombos navigációnál húzz felfelé a fogantyúról (a koppintás a navigációs gombok felett lenne). A navigációs mód váltása azonnal érvényes.\n" +
        "\u2022 A Beállítások, az első bekapcsoláskori bemutató és az útmutató most pontosan elmagyarázza, melyik kiváltót használja a telefonod. Nyitott billentyűzetnél továbbra is nulla a kiváltóterület."),
    ChangelogEntry("0.89.0", 95,
        "Menus in logical order, wording that makes sense",
        "\u2022 Every menu reordered general to specific: Taskbar is now on/off, screens, summon, swipe rule; dock size before what fills it; capsule access before the test button; hidden-apps entry and security before Open; search provider and permissions before Open.\n" +
        "\u2022 Settings lists follow the same logic (Discover sources before interests, capsule access before overlay, learning before locked apps, wizard before tutorial) and the setup wizard no longer hides gestures inside Appearance; its summary follows step order.\n" +
        "\u2022 Labels and descriptions audited in context: no more \u201cOff = gradient\u201d, outdated taskbar handle text fixed, duplicate wallpaper switch and duplicate search title removed, Version now shows the real version.\n" +
        "\u2022 Pop-up window only appears where it can work (freeform-capable phones and Samsung), in dock and taskbar menus and the drag hint \u2014 elsewhere drag up means split screen.",
        "Menük logikus sorrendben, érthető szövegek",
        "\u2022 Minden menü általánostól a konkrét felé rendezve: a Tálca most be/ki, képernyők, előhívás, húzási szabály; a dokkoló mérete azelőtt, ami kitölti; a kapszula-hozzáférés a tesztgomb előtt; a rejtett alkalmazások belépése és biztonsága a Megnyitás előtt; keresőszolgáltató és engedélyek a Megnyitás előtt.\n" +
        "\u2022 A beállításlisták ugyanezt a logikát követik (Discover-források az érdeklődések előtt, kapszula-hozzáférés az átfedés előtt, tanulás a zárolt alkalmazások előtt, varázsló az útmutató előtt), és a beállítási varázsló már nem rejti a mozdulatokat a Megjelenésbe; összefoglalója a lépések sorrendjét követi.\n" +
        "\u2022 Címkék és leírások szövegkörnyezetben átnézve: nincs több \u201cKi = színátmenet\u201d, elavult Tálca-fogantyú szöveg javítva, duplikált háttérkép-kapcsoló és duplikált keresőcím eltávolítva, a Verzió most a valós verziót mutatja.\n" +
        "\u2022 A felugró ablak csak ott jelenik meg, ahol működik (freeform-képes telefonok és Samsung), a dokkoló és Tálca menüjében és a húzási jelzésben \u2014 máshol a felfelé húzás osztott képernyőt jelent."),
    ChangelogEntry("0.88.0", 94,
        "Taskbar pixel-exact, screen choice, tidier menus",
        "\u2022 Dock and taskbar positions still differed: the taskbar guessed the frame from system insets and double-counted them. The launcher now records its exact frame and the taskbar measures its own window offset, padding only the remainder \u2014 pixel-exact side and bottom.\n" +
        "\u2022 Foldable users can choose the taskbar on both screens, inner only, or outer only (Settings and setup wizard; hidden on slab phones).\n" +
        "\u2022 Every menu reviewed for logic and uniformity: one section-heading style, the Taskbar settings use the same collapsible card as the rest of Dock settings, filler comments removed.",
        "Tálca képpontpontosan, képernyőválasztás, rendezettebb menük",
        "\u2022 A dokkoló és a Tálca helyzete még mindig eltért: a Tálca a rendszerbetétekből találgatta a keretet és kétszer számolta őket. A kezdőképernyő most rögzíti a pontos keretét, a Tálca pedig megméri a saját ablaka eltolását, és csak a maradékot pótolja \u2014 képpontpontosan oldalt és alul.\n" +
        "\u2022 Az összecsukható telefonok felhasználói választhatnak: Tálca mindkét képernyőn, csak a belsőn vagy csak a külsőn (Beállítások és varázsló; slab telefonon rejtett).\n" +
        "\u2022 Minden menü logikája és egységessége átnézve: egy szakaszcím-stílus, a Tálca beállításai ugyanazt az összecsukható kártyát használják, mint a Dokkoló többi része, töltelékkommentek eltávolítva."),
    ChangelogEntry("0.87.0", 93,
        "Taskbar sits exactly where the dock sits",
        "\u2022 The side taskbar sat ever so slightly lower than the launcher dock, breaking the illusion that it is the same dock. The launcher rail lives between the status and navigation bars while the taskbar overlay spanned the full screen height, so the copied geometry resolved in a taller frame. The taskbar now uses the identical frame \u2014 dock and search pill land on the exact launcher pixels, side and bottom alike.\n" +
        "\u2022 Dock position options now read Left, Bottom, Right everywhere (Customise dock, Settings, setup wizard).\n" +
        "\u2022 Swiping up or down on the extended capsule only scrolls between notification cards \u2014 at either end, or with a single card, it does nothing instead of minimising or dismissing.",
        "A Tálca pontosan ott ül, ahol a dokkoló",
        "\u2022 Az oldalsó Tálca egy hajszállal lejjebb ült, mint a kezdőképernyő dokkolója, megtörve azt az illúziót, hogy ugyanaz a dokkoló. A kezdőképernyő sínje az állapotsáv és a navigációs sáv között él, míg a Tálca átfedése a teljes képernyőmagasságot átfogta, így a másolt geometria magasabb keretben oldódott fel. A Tálca most ugyanazt a keretet használja \u2014 a dokkoló és a keresőgombok pontosan a kezdőképernyő képpontjaira kerülnek, oldalt és alul egyaránt.\n" +
        "\u2022 A dokkolópozíció opciói most mindenhol Bal, Alsó, Jobb sorrendben olvashatók (Dokkoló testreszabása, Beállítások, beállítási varázsló).\n" +
        "\u2022 A kiterjesztett kapszulán felfelé vagy lefelé húzva csak az értesítési kártyák között görgethetsz \u2014 bármelyik végén, vagy egyetlen kártyával, nem történik semmi minimalizálás vagy elvetés helyett."),
    ChangelogEntry("0.86.0", 92,
        "Taskbar trigger truly gone while the keyboard is open",
        "• v85's keyboard watcher never actually received the keyboard signal — Android does not send it to a non-focusable overlay without a specific flag, so the taskbar trigger stayed live over Messenger's send button. That flag is now set, and a second independent signal (the watcher window shrinking as the keyboard opens) backs it up. While the keyboard is open the taskbar has zero trigger area: nothing at the screen edge can eat a send tap.",
        "A Tálca kiváltója valóban eltűnik nyitott billentyűzetnél",
        "• A v85 billentyűzetfigyelője valójában sosem kapta meg a billentyűzet jelét — az Android egy külön jelző nélkül nem küldi el nem fókuszálható átfedő ablaknak, így a Tálca kiváltója aktív maradt a Messenger küldés gombja felett. Ez a jelző most be van állítva, és egy második, független jel (a figyelőablak összehúzódása a billentyűzet nyitásakor) is alátámasztja. Nyitott billentyűzetnél a Tálcának nulla kiváltóterülete van: semmi sem nyelheti el a küldés koppintását a képernyő szélén."),
    ChangelogEntry("0.85.0", 91,
        "Taskbar stays away while the keyboard is open",
        "• The taskbar trigger and the summoned taskbar now hide while the keyboard is open, in every dock position — it can no longer be summoned over the keys or the send button. The root cause: the edge-to-edge taskbar window stopped receiving keyboard signals, so it never knew the keyboard was there. A dedicated invisible probe window now watches for the keyboard. The Live Capsule is unaffected.\n" +
        "• Search panel chips now follow the dock pill order — provider first, Search device second (Dávid).",
        "A Tálca távol marad nyitott billentyűzetnél",
        "• A Tálca kiváltója és az előhívott Tálca most elrejtőzik, amíg a billentyűzet nyitva van, minden dokkolópozícióban — többé nem hívható elő a billentyűk vagy a küldés gomb fölé. Az ok: a képernyő széléig érő Tálca-ablak nem kapott billentyűzetjeleket, így nem tudta, hogy ott a billentyűzet. Most egy külön, láthatatlan figyelőablak figyeli a billentyűzetet. Az Élő Kapszulát nem érinti.\n" +
        "• A keresőpanel gombjai most a dokkoló sorrendjét követik — először a keresőszolgáltató, másodszor az Eszköz keresése (Dávid)."),
    ChangelogEntry("0.84.0", 90,
        "Capsule edge aligned with dock, grid size fix, trigger touch size",
        "\u2022 A wide minimised capsule now anchors its actual edge at the dock's edge inset, exactly in line with the dock \u2014 the estimate-based centring left it a few dp short.\n" +
        "\u2022 Home grid size in Settings now changes the layout you actually see: with a bottom dock it was editing a different layout, so 8x8 stayed 5x5 on a slab phone (D\u00e1vid). Icons and widgets reflow safely.\n" +
        "\u2022 Taskbar trigger touch area is now halfway between the last two sizes (side 29x185dp, bottom 165x34dp) \u2014 easier to hit, still clear of edge buttons.",
        "Kapszula széle a dokkolóhoz igazítva, rácsjavítás, kiváltó érintőméret",
        "\u2022 A széles minimalizált kapszula most a valódi szélét rögzíti a dokkoló széléhez, pontosan egy vonalban a dokkolóval \u2014 a becslésen alapuló központosítás néhány dp-vel elmaradt.\n" +
        "\u2022 A kezdőképernyő-rács mérete a Beállításokban most azt az elrendezést módosítja, amelyet tényleg látsz: alsó dokkolónál másik elrendezést szerkesztett, így a 8x8 5x5 maradt slab telefonon (Dávid). Az ikonok és widgetek biztonságosan átrendeződnek.\n" +
        "\u2022 A Tálca kiváltójának érintőterülete most félúton van az utolsó két méret között (oldalt 29x185dp, alul 165x34dp) \u2014 könnyebb eltalálni, továbbra sem zavarja a szélső gombokat."),
    ChangelogEntry("0.83.0", 89,
        "Wide capsule closer to edge, smaller taskbar trigger touch area",
        "• A minimised capsule as wide as the dock or wider now sits as close to the screen edge as the dock (7dp inset, was 10dp); narrower capsules keep their existing inset.\n" +
        "• Tap outside the extended capsule to retract it to minimised, on the launcher and over other apps (not while reply-typing; an ongoing call still lands on its bubble).\n" +
        "• The taskbar trigger's touch area is smaller (side 22x150dp, bottom 140x28dp) so it no longer interferes with app buttons at the screen edge like chat send. The faint handle looks the same; tap and swipe still summon, and it still hides while the keyboard is open.",
        "A széles kapszula közelebb a szélhez, kisebb Tálca-kiváltó érintőterület",
        "• A dokkolóval egyforma széles vagy szélesebb minimalizált kapszula most olyan közel ül a képernyő széléhez, mint a dokkoló (7dp távolság, korábban 10dp); a keskenyebb kapszulák megtartják a meglévő távolságot.\n" +
        "• Koppints a kiterjesztett kapszulán kívülre a minimalizáláshoz, a kezdőképernyőn és más alkalmazások felett is (válaszírás közben nem; a folyamatban lévő hívás továbbra is a buborékjára érkezik).\n" +
        "• A Tálca kiváltójának érintőterülete kisebb (oldalt 22x150dp, alul 140x28dp), így nem zavarja a képernyő szélén lévő gombokat, például a csevegés küldés gombját. A halvány fogantyú ugyanúgy néz ki; koppintás és húzás továbbra is előhívja, billentyűzetnél továbbra is elrejtőzik."),
    ChangelogEntry("0.82.0", 88,
        "Split screen deep fix, pancake as faint as taskbar handle",
        "• Split screen deep fix: the launch window is now a real opaque resizeable window (a translucent one cannot hold a split pane), launches once it is in front, and hands its pane back without collapsing the split. Samsung multi-window support is declared. If the device still refuses split, Boo(k) now says so instead of silently opening full screen — Pop-up window remains the working route.\n" +
        "• Capsule pancake is now only as visible as the taskbar trigger: same slim width and faintness.",
        "Osztott képernyő mélyjavítás, a palacsinta olyan halvány, mint a Tálca fogantyúja",
        "• Osztott képernyő mélyjavítás: az indítóablak most valódi átlátszatlan, átméretezhető ablak (az áttetsző nem tud osztott panelt tartani), akkor indít, amikor elöl van, és az osztás összeomlasztása nélkül adja vissza a panelt. A Samsung többablakos támogatás deklarálva. Ha a készülék továbbra is elutasítja az osztást, a Boo(k) most szól, ahelyett hogy csendben teljes képernyőn nyitna — a felugró ablak marad a működő út.\n" +
        "• A kapszula palacsintája most csak annyira látható, mint a Tálca fogantyúja: ugyanaz a vékony szélesség és halványosság."),
    ChangelogEntry("0.81.0", 87,
        "Split screen rework, shorter pancake, bottom taskbar tap-only",
        "• Split screen reworked: it now launches through a foreground window so Android can actually enter split-screen, then hands that pane back to the app you were in.\n" +
        "• Capsule pancake is shorter.\n" +
        "• New option, on by default: only the side-dock taskbar can be swiped out — the bottom taskbar opens by tap only, no swipe up.",
        "Osztott képernyő átdolgozás, rövidebb palacsinta, alsó Tálca csak koppintással",
        "• Az osztott képernyő átdolgozva: most előtérben lévő ablakon keresztül indul, így az Android valóban osztott képernyőbe léphet, majd visszaadja azt a panelt az alkalmazásnak, amelyben voltál.\n" +
        "• A kapszula palacsintája rövidebb.\n" +
        "• Új beállítás, alapból bekapcsolva: csak az oldalsó dokkolós Tálca húzható ki — az alsó Tálca csak koppintással nyílik, felfelé húzással nem."),
    ChangelogEntry("0.80.0", 86,
        "Taskbar menu readable, split screen fix",
        "• Taskbar long-press menu is now an opaque sheet with buttons stacked vertically beside the dock — no more see-through chips over the app.\n" +
        "• Split screen from the taskbar menu and drag now launches as an explicit adjacent task while the current app is still in front, so it pairs with that app instead of being ignored.",
        "Olvasható tálcamenü, osztott képernyő javítás",
        "• A Tálca hosszú nyomásos menüje most átlátszatlan lap, függőlegesen egymás alatt lévő gombokkal a dokkoló mellett — nincs több átlátszó gomb az alkalmazás fölött.\n" +
        "• Az osztott képernyő a Tálca menüjéből és húzásból most kifejezett szomszédos feladatként indul, amíg az aktuális alkalmazás elöl van, így azzal párosul, ahelyett hogy figyelmen kívül maradna."),
    ChangelogEntry("0.79.0", 85,
        "Fainter taskbar handle and fused search fix",
        "• Taskbar handle is now at least as invisible as the capsule pancake — slimmer, fainter, no frame, just faint grip dots at the screen edge.\n" +
        "• Bottom taskbar handle sits at the very edge of the screen, not above the gesture bar; the summoned taskbar dock now lands on its exact launcher position too.\n" +
        "• Fused search buttons no longer half-disappear in a side dock — both buttons stay fully visible (the dock now reserves their space when sizing icons), in the taskbar copy as well.",
        "Halványabb tálcafogantyú és olvasztott keresés javítás",
        "• A Tálca fogantyúja most legalább olyan láthatatlan, mint a kapszula palacsintája — vékonyabb, halványabb, keret nélkül, csak halvány fogópontok a képernyő szélén.\n" +
        "• Az alsó tálcafogantyú a képernyő legalsó szélén ül, nem a gesztussáv fölött; az előhívott Tálca dokkolója is pontosan a kezdőképernyős helyére kerül.\n" +
        "• Az olvasztott keresőgombok többé nem tűnnek el félig oldalsó dokkolóban — mindkét gomb teljesen látható marad (a dokkoló most helyet tart nekik az ikonméretezésnél), a Tálca másolatában is."),
    ChangelogEntry("0.78.0", 84,
        "Taskbar handle, drag fixes and dock polish",
        "• Taskbar now truly slides in from its own side or the bottom (not the corner), and swipes back toward the edge to hide.\n" +
        "• New taskbar handle like the capsule pancake: a slim pill peeking from the screen edge on the dock's side, so the bottom taskbar is easy to summon; it still hides while the keyboard is open.\n" +
        "• Taskbar icons can again be dragged to split screen / pop-up window and long-pressed for the menu. Bubble mode only appears where it can actually work (Pixel, Android 17+).\n" +
        "• App Library dock no longer jumps up compared with home; fused/hidden bottom dock sits at the correct height too.\n" +
        "• Fused search buttons in a side dock stay vertical, like the pill.\n" +
        "• Long-press the search buttons for a Search options pop-up (style + provider).\n" +
        "• Dock settings sorted into Position & apps / Behaviour / Search buttons / Taskbar sections.\n" +
        "• Taskbar quick toggle in the page-edit menu, synced with Settings.\n" +
        "• New Frameless dock & search option (Settings, Home screen, Dock, Behaviour): no background or frame, icons float on the wallpaper; taskbar copy follows.\n" +
        "• Settings reordered most-used first with filler comments removed.",
        "Tálca fogantyú, húzásjavítások és dokkoló finomítás",
        "• A Tálca most valóban a saját oldaláról vagy alulról csúszik be (nem a sarokból), és a szél felé visszahúzva elrejtőzik.\n" +
        "• Új tálcafogantyú, mint a kapszula palacsintája: vékony gomb kandikál ki a képernyő szélén a dokkoló oldalán, így az alsó tálca könnyen előhívható; billentyűzetnél továbbra is elrejtőzik.\n" +
        "• A tálcaikonok újra húzhatók osztott képernyőre / felugró ablakba, és hosszan nyomva előjön a menü. A buborék mód csak ott jelenik meg, ahol valóban működik (Pixel, Android 17+).\n" +
        "• Az Alkalmazáskönyvtár dokkolója már nem ugrik fel a kezdőképernyőhöz képest; az olvasztott/rejtett alsó dokkoló is a helyes magasságban van.\n" +
        "• Az olvasztott keresőgombok oldalsó dokkolóban függőlegesek maradnak, mint a gomb.\n" +
        "• Hosszan nyomva a keresőgombokat előjön a Keresési beállítások felugró (stílus + szolgáltató).\n" +
        "• A Dokkoló beállítások Helyzet és alkalmazások / Viselkedés / Keresőgombok / Tálca szakaszokra rendezve.\n" +
        "• Tálca gyorskapcsoló az oldalszerkesztő menüben, a Beállításokkal szinkronban.\n" +
        "• Új Keret nélküli dokkoló és keresés lehetőség (Beállítások, Kezdőképernyő, Dokkoló, Viselkedés): nincs háttér vagy keret, az ikonok a háttérképen lebegnek; a Tálca másolata követi.\n" +
        "• A Beállítások a leggyakrabban használtakkal kezdődnek, a felesleges megjegyzések eltávolítva."),
    ChangelogEntry("0.77.0", 83,
        "Search buttons, taskbar slide and changelog in Settings",
        "• Search buttons now keep the App Library form (full size, round buttons) at the home position on every page — no more squashed pill on home or higher pill in the Library.\n" +
        "• New search-button styles (Dávid's idea): Separate (the original pill), Fused with dock (search buttons inside the dock after a separator), or Hidden (no visual buttons; open search with a swipe gesture). Settings, Home screen, Dock; the taskbar copy follows your choice.\n" +
        "• Taskbar slides in from its own edge and swipes back toward the edge to hide, bottom included; a short upward flick in the navigation area now summons it from the bottom.\n" +
        "• First time the taskbar is turned on, a showcase picture highlights exactly where its invisible trigger lives.\n" +
        "• No more What's new pop-up after updating — the changelog lives in Settings, About & access, Changelog.\n" +
        "• Minimised capsule shows one icon per app with a count badge — no duplicate icons for the same app.",
        "Keresőgombok, tálca csúszás és változásnapló a Beállításokban",
        "• A keresőgombok most minden oldalon az Alkalmazáskönyvtár formáját tartják (teljes méret, kerek gombok) a kezdőképernyős helyen — nincs többé összenyomott gomb a kezdőképernyőn vagy magasabb a Könyvtárban.\n" +
        "• Új keresőgomb-stílusok (Dávid ötlete): Külön (az eredeti gomb), Dokkolóba olvasztva (keresőgombok a dokkolóban elválasztó után), vagy Rejtett (nincs látható gomb; keresés húzógesztussal). Beállítások, Kezdőképernyő, Dokkoló; a Tálca másolata követi a választásod.\n" +
        "• A Tálca a saját széléről csúszik be, és a szél felé visszahúzva elrejtőzik, alul is; rövid felfelé pöccintés a navigációs területen most alulról is előhívja.\n" +
        "• A Tálca első bekapcsolásakor bemutató kép emeli ki pontosan, hol él a láthatatlan kiváltója.\n" +
        "• Nincs többé Újdonságok felugró frissítés után — a változásnapló a Beállítások, Névjegy és hozzáférés, Változásnapló alatt él.\n" +
        "• A kicsinyített kapszula alkalmazásonként egy ikont mutat darabszám-jelvénnyel — nincs duplikált ikon ugyanahhoz az alkalmazáshoz."),
    ChangelogEntry("0.76.0", 82,
        "Dock placement and taskbar trigger",
        "• Bottom dock now sits in exactly the same place on home, App Library, Discover and category pages — the lower Library placement everywhere, with the search buttons lowered to centre on it. The page indicator sits clear above the dock instead of hiding behind it.\n" +
        "• Taskbar trigger no longer covers your keyboard: it lives only inside the system navigation area — bottom strip for a bottom dock, slim edge strip on the dock's side for a side dock — and hides while the keyboard is open, and is invisible — it never covers apps, with gesture or button navigation.\n" +
        "• Capsule now contains all shade notifications except silent ones, and ✕ dismisses only that one. Taskbar shows a one-time pop-up explaining its invisible trigger when first turned on.\n" +
        "• Tutorial reopens on its contents page with your place highlighted and a Resume button; Contents is reachable from every step, and scrolling content fades at the edges.\n" +
        "• Media capsule play/pause now follows the real playback state live (paused shows play), and the coloured button uses the app colour — YouTube red, grey buttons stay grey.\n" +
        "• Summoned taskbar is now a 100% visual copy of your dock and search buttons in their exact launcher position, including smart fill, recents setting, folders and icon size.",
        "Dokkoló elhelyezés és tálca kiváltó",
        "• Az alsó dokkoló most pontosan ugyanott van a kezdőképernyőn, az Alkalmazáskönyvtárban, a Felfedezésben és a kategóriaoldalakon — mindenhol az alacsonyabb könyvtári elhelyezés, a keresőgombok hozzá igazítva középre. Az oldaljelző tisztán a dokkoló felett van, nem mögötte rejtőzik.\n" +
        "• A Tálca kiváltója már nem takarja a billentyűzetet: csak a rendszer navigációs területén él — alsó sáv alsó dokkolónál, vékony szélső sáv a dokkoló oldalán oldalsó dokkolónál — és billentyűzetnél elrejtőzik. Sosem takar tartalmat, gesztusos vagy gombos navigációval sem.\n" +
        "• A kapszula most minden sávértesítést tartalmaz a némák kivételével, és a ✕ csak azt az egyet törli. A Tálca egyszeri felugróban magyarázza láthatatlan kiváltóját bekapcsoláskor.\n" +
        "• Az útmutató a tartalomoldalon nyílik újra, a helyed kiemelve és Folytatás gombbal; a Tartalom minden lépésből elérhető, a görgetett tartalom a széleken elhalványul.\n" +
        "• A média kapszula lejátszás/szünet most élőben követi a valós állapotot (szünetnél lejátszás látszik), a színes gomb pedig az alkalmazás színét használja — YouTube piros, a szürkék szürkék maradnak.\n" +
        "• Az előhívott Tálca most a dokkolód és keresőgombjaid 100%-os vizuális másolata, pontosan a kezdőképernyős helyükön, okos kitöltéssel, legutóbbiak beállítással, mappákkal és ikonmérettel együtt."),
    ChangelogEntry("0.75.0", 81,
        "Capsule icon, tutorial and dock polish",
        "• Split screen from the launcher no longer pulls your most recent app into the other pane — use the taskbar over an app, where the current app stays.\n" +
        "• Taskbar blends with system UI, never shows on the launcher beside the dock, and summoned it mimics your dock + search buttons exactly.\n" +
        "• Dock settings redesigned: equal cards, Taskbar in its own section, total icons beside its preview.\n" +
        "• Tutorial navigation fits properly — Next is a proper pill, skips on their own row.\n" +
        "• Bottom dock is thicker with bigger icons, centred with the search buttons; recent apps only show when they fit without shrinking the dock.\n" +
        "• The media play/pause icon in the minimised and expanded capsule is now drawn geometry centred exactly on the capsule midline — no longer off centre vertically.",
        "Kapszula ikon, útmutató és dokkoló finomítás",
        "• Az osztott képernyő a kezdőképernyőről már nem húzza be a legutóbbi alkalmazást a másik oldalra — használd a Tálcát egy alkalmazás felett, ahol a jelenlegi marad.\n" +
        "• A Tálca belesimul a rendszerfelületbe, a kezdőképernyőn a dokkoló mellett sosem jelenik meg, előhívva pedig pontosan a dokkolót és keresőgombokat utánozza.\n" +
        "• A Dokkoló beállítások újratervezve: egyforma kártyák, a Tálca külön szakaszban, az ikonszám az előnézet mellett.\n" +
        "• Az útmutató navigációja rendesen elfér — a Tovább rendes gomb, a kihagyások külön sorban.\n" +
        "• Az alsó dokkoló vastagabb, nagyobb ikonokkal, a keresőgombokkal egy vonalban középen; a legutóbbi alkalmazások csak akkor látszanak, ha nem kicsinyítik a dokkolót.\n" +
        "• A média lejátszás/szünet ikon a kicsinyített és kibontott kapszulában most rajzolt, pontosan a kapszula középvonalára igazítva — már nem csúszik el függőlegesen."),
    ChangelogEntry("0.74.0", 80,
        "Taskbar, tutorial and widget fixes",
        "• Optional Taskbar: a summonable bar over other apps with your dock apps and recents. Turn it on in Settings, Home screen, Dock. The handle sits above the navigation bar and away from the back-gesture edges, so summoning never fights system navigation.\n" +
        "• Drag a taskbar icon up-left/up/up-right for split screen, up for a pop-up window; long-press any dock or taskbar icon for Open / Split screen / Pop-up window. Android only allows app bubbles for notifications, so other apps cannot be bubbled.\n" +
        "• Capsule ✕ now also dismisses the notification from the shade (ongoing calls/media stay).\n" +
        "• Search buttons stay vertical even with a bottom dock, giving the dock more room and bigger icons.\n" +
        "• Upscaled widgets now show their whole picture, centred — no more cropping at 125/150/200%.\n" +
        "• Tutorial rebuilt: sections, contents, skip step/section/all, resume where you left off, pictures for every step — including how to move apps between categories.\n" +
        "• Extended capsule now stays for 3 seconds (calls still stay until they end).\n" +
        "• Media play icon optically centred in the capsule.\n" +
        "• This changelog: What's new after every update, full history in Settings, About & access, Changelog.",
        "Tálca, útmutató és widget javítások",
        "• Választható Tálca: előhívható sáv más alkalmazások felett a dokkoló alkalmazásaiddal és a legutóbbiakkal. Bekapcsolás: Beállítások, Kezdőképernyő, Dokkoló. A fogantyú a navigációs sáv felett és a vissza-gesztus szélektől távol van.\n" +
        "• Húzz egy tálcaikont fel-balra/fel/fel-jobbra osztott képernyőhöz, fel felugró ablakhoz; hosszan nyomva bármely dokkoló- vagy tálcaikont: Megnyitás / Osztott képernyő / Felugró ablak. Az Android csak értesítésekhez enged buborékot.\n" +
        "• A kapszula ✕ most az értesítést is törli a sávból (folyamatban lévő hívás/média marad).\n" +
        "• A keresőgombok alsó dokkolónál is függőlegesek maradnak, így a dokkolónak több hely és nagyobb ikonok jutnak.\n" +
        "• A felnagyított widgetek most a teljes képet mutatják, középre igazítva — nincs vágás 125/150/200%-on.\n" +
        "• Új útmutató: szakaszok, tartalom, lépés/szakasz/mind kihagyása, folytatás onnan, ahol abbahagytad, képek minden lépéshez — az alkalmazások kategóriák közötti áthelyezésével együtt.\n" +
        "• A kibontott kapszula most 3 másodpercig marad (hívások továbbra is a végéig).\n" +
        "• A média lejátszás ikon optikailag középre igazítva a kapszulában.\n" +
        "• Ez a változásnapló: Újdonságok minden frissítés után, teljes előzmény a Beállítások, Névjegy és hozzáférés, Változásnapló alatt."),
    ChangelogEntry("0.73.0", 79,
        "Tutorial and widget taps",
        "Optional tutorial, upscaled widgets clickable over their whole area, setup wizard re-run starts from the beginning.",
        "Útmutató és widget koppintások",
        "Választható útmutató, felnagyított widgetek teljes felületen kattinthatók, a beállítóvarázsló újrafuttatása elölről indul."),
    ChangelogEntry("0.72.0", 78,
        "Slab search and icon polish",
        "Slab search bar full height, dock last icon unclipped, search buttons no longer jump between home and Library, 1px icon edge clip fixed, widget content unclipped.",
        "Slab keresés és ikon finomítás",
        "Slab keresősáv teljes magasságú, a dokkoló utolsó ikonja nem vágódik, a keresőgombok nem ugranak, 1px ikonél-vágás javítva, widget tartalom nem vágódik."),
    ChangelogEntry("0.71.0", 77,
        "Dock recents option",
        "Recent apps in dock can be turned off; side-dock category icons no longer squashed; bottom dock always shows your dock apps first.",
        "Dokkoló legutóbbiak opció",
        "A dokkoló legutóbbi alkalmazásai kikapcsolhatók; oldalsó dokkolónál a kategóriaikonok nem nyomódnak össze; alsó dokkolónál mindig a saját alkalmazásaid látszanak először."),
    ChangelogEntry("0.70.0", 76,
        "Background tint slider",
        "Background tint slider (white, clear, black) with automatic text contrast; label wrapping audit; dynamic AI assistant list; stuck test capsule fixed.",
        "Háttérárnyalat csúszka",
        "Háttérárnyalat csúszka (fehér, tiszta, fekete) automatikus szövegkontraszttal; címketörés ellenőrzés; dinamikus AI asszisztens lista; beragadt teszt kapszula javítva."))

@Composable
fun ChangelogList() {
    val theme = LocalDuoTheme.current
    val hungarian = I18nState.lang == "hu"
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        changelogEntries.forEach { e ->
            Column {
                Text("Boo(k) ${e.version}",
                    color = theme.accent, fontSize = 15.sp,
                    fontWeight = FontWeight.Bold)
                Text(if (hungarian) e.titleHu else e.titleEn,
                    color = theme.onSheet, fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(vertical = 4.dp))
                Text(if (hungarian) e.bodyHu else e.bodyEn,
                    color = theme.onSheet.copy(alpha = .78f),
                    fontSize = 14.sp, lineHeight = 21.sp)
            }
        }
    }
}

