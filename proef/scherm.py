"""Loopt de app door op een echte Android en controleert wat er op de opslag gebeurt. Uitslag in uitslag/."""
import os, re, subprocess, time, traceback, io, random, zipfile
from PIL import Image, ImageDraw

PKG = "nl.ltc.bestanden"
S = "/storage/emulated/0"
UIT = "uitslag/scherm"
os.makedirs(UIT, exist_ok=True)
fouten = []
# "[alleen speler, zip]" in het bericht van een commit draait alleen die stappen
ALLEEN = [n.strip() for m in re.findall(r"\[alleen ([^\]]+)\]", os.environ.get("BERICHT", "")) for n in m.split(",")]


def adb(*a, binair=False, tijd=180):
    r = subprocess.run(["adb", *a], capture_output=True, timeout=tijd)
    return r.stdout if binair else r.stdout.decode(errors="replace")


def sh(opdracht, tijd=180):
    return adb("shell", opdracht, tijd=tijd)


def beeld(naam):
    png = adb("exec-out", "screencap", "-p", binair=True)
    b = Image.open(io.BytesIO(png)).convert("RGB")
    b.thumbnail((720, 1200))
    b.save(f"{UIT}/{naam}.jpg", quality=80)


def boom():
    for _ in range(6):
        sh("rm -f /sdcard/ui.xml; uiautomator dump /data/local/tmp/ui.xml > /dev/null 2>&1")
        x = sh("cat /data/local/tmp/ui.xml")
        # het beginscherm van deze langzame telefoon hangt soms; dat venster ligt dan over de app heen
        if "isn't responding" in x or "isn&apos;t responding" in x:
            m = re.search(r'text="Wait"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', x)
            if m:
                a, b, c, d = map(int, m.groups()); sh(f"input tap {(a + c) // 2} {(b + d) // 2}"); time.sleep(1); continue
        if "<node" in x:
            return x
        time.sleep(0.5)
    return ""


def vind(tekst, deel=False):
    for m in re.finditer(r"<node [^>]*>", boom()):
        n = m.group(0)
        t = re.search(r'text="([^"]*)"', n).group(1)
        d = re.search(r'content-desc="([^"]*)"', n).group(1)
        if tekst in (t, d) or (deel and (tekst in t or tekst in d)):
            x1, y1, x2, y2 = map(int, re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', n).groups())
            return (x1 + x2) // 2, (y1 + y2) // 2
    return None


def wacht(tekst, deel=False, sec=12):
    eind = time.time() + sec
    while time.time() < eind:
        p = vind(tekst, deel)
        if p:
            return p
        time.sleep(0.3)
    raise AssertionError(f"niet in beeld: {tekst}")


def tik(tekst, deel=False, sec=12):
    x, y = wacht(tekst, deel, sec)
    sh(f"input tap {x} {y}")
    time.sleep(0.7)


def rij(tekst):
    """Tikt een rij in de lijst aan; scrolt eerst omlaag en dan omhoog tot hij vrij in beeld staat."""
    for keer in range(26):
        p = vind(tekst)
        if p and 480 < p[1] < 1880:
            sh(f"input tap {p[0]} {p[1]}")
            time.sleep(0.7)
            return
        omlaag = keer < 8
        sh("input swipe 400 1500 400 900 250" if omlaag else "input swipe 400 900 400 1500 250")
        time.sleep(0.5)
    raise AssertionError(f"niet in de lijst: {tekst}")


def terug():
    sh("input keyevent 4")
    time.sleep(0.6)


def lees(pad):
    return sh(f"cat '{S}/{pad}' 2>/dev/null")


def is_er(pad):
    return "ja" in sh(f"[ -e '{S}/{pad}' ] && echo ja")


def zeker(waar, wat):
    print(("GOED  " if waar else "FOUT  ") + wat, flush=True)
    if not waar:
        fouten.append(wat)


def start():
    sh(f"am start -W -n {PKG}/nl.ltc.bestanden.MainActivity")
    time.sleep(1.5)


def stop():
    """Zonder waarschuwing, zoals Xiaomi dat kan doen."""
    sh(f"am force-stop {PKG}")


def foto(pad, i):
    r = random.Random(i)
    b = Image.new("RGB", (1600, 1200), tuple(r.randrange(40, 200) for _ in range(3)))
    t = ImageDraw.Draw(b)
    for _ in range(12):
        x, y = r.randrange(1600), r.randrange(1200)
        t.ellipse([x, y, x + r.randrange(80, 500), y + r.randrange(80, 500)], fill=tuple(r.randrange(256) for _ in range(3)))
    b.save(pad, quality=88)


def klaarzetten():
    adb("root"); time.sleep(3); adb("wait-for-device")
    print(adb("install", "-r", "-g", "uitslag/LTC-Bestanden.apk"))
    w = "/tmp/proef"
    for d in ("DCIM/Camera", "Pictures/Fotobibliotheek/2026/Zee", "Download/Reis", "Documents/School", "Documents/Bewaard"):
        os.makedirs(f"{w}/{d}", exist_ok=True)
    for i in range(30):
        foto(f"{w}/DCIM/Camera/IMG_2026{i:04}.jpg", i)
    for i in range(6):
        foto(f"{w}/Pictures/Fotobibliotheek/2026/Zee/zee{i}.jpg", 100 + i)
        foto(f"{w}/Download/Reis/strand{i}.jpg", 200 + i)
    for n in ("Factuur.pdf", "Notities.txt", "Een hele lange bestandsnaam van een verslag dat niet op een regel past versie 12 definitief.docx", "Lied.mp3", "app.apk"):
        open(f"{w}/Download/{n}", "w").write("nieuw " + n)
    open(f"{w}/Documents/Factuur.pdf", "w").write("oud Factuur.pdf")
    open(f"{w}/Documents/School/rooster.txt", "w").write("rooster")
    with zipfile.ZipFile(f"{w}/Download/Pakket.zip", "w") as z:
        z.writestr("leesmij.txt", "hallo"); z.writestr("map/diep.txt", "diep")
    # twee echte video's: een lange liggende met een lopende klok in beeld, en een korte staande
    # Proefvideo speelt met software af. Chip is dezelfde video voor de nagebootste videochip.
    for naam, maat, duur, vorm in (("Proefvideo", "960x540", 240, ["mpeg4", "-q:v", "6"]), ("Chip", "960x540", 240, ["libx264", "-preset", "ultrafast"]), ("Staand", "540x960", 20, ["mpeg4", "-q:v", "6"])):
        subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "lavfi", "-i", f"testsrc=s={maat}:r=25:d={duur}", "-f", "lavfi", "-i", f"sine=440:d={duur}", "-c:v", *vorm,
                        "-pix_fmt", "yuv420p", "-g", "50", "-c:a", "aac", "-shortest", f"{w}/Download/{naam}.mp4"], check=True)
    open(f"{w}/Download/Oud verslag.pdf", "w").write("oud")
    for d in os.listdir(w):
        adb("push", f"{w}/{d}", f"{S}/", tijd=600)
    # rechtstreeks op schijf, anders duurt het minuten
    sh("mkdir -p /data/media/0/Download/Veel && cd /data/media/0/Download/Veel && for i in $(seq 1 10000); do echo -n > bestand$i.txt; done; chown -R media_rw:media_rw /data/media/0/Download/Veel", tijd=600)
    sh(f"dd if=/dev/urandom of={S}/Download/film.mp4 bs=1048576 count=900", tijd=600)
    sh(f"touch -t 202601151200 '{S}/Download/Oud verslag.pdf'")
    sh(f"content call --method scan_volume --uri content://media --arg external_primary", tijd=300)
    sh("settings put system screen_off_timeout 1800000; settings put system accelerometer_rotation 0; settings put system user_rotation 0; settings put global hide_error_dialogs 1; settings put secure immersive_mode_confirmations confirmed; settings put global window_animation_scale 1; logcat -c")


def stap(naam, f):
    print(f"\n== {naam}", flush=True)
    try:
        f()
    except Exception as e:
        fouten.append(f"{naam}: {e}")
        print("FOUT  " + naam + ": " + "".join(traceback.format_exception_only(e)).strip(), flush=True)
        beeld("fout-" + re.sub(r"\W+", "-", naam))
        stop(); start()


def toegang():
    start(); boom(); beeld("01-toegang")
    zeker(vind("Toegang geven") is not None, "vraagt eerst toegang")
    sh(f"appops set --uid {PKG} MANAGE_EXTERNAL_STORAGE allow")
    stop(); start(); wacht("Download"); beeld("02-start")


def bladeren():
    tik("Download"); beeld("03-download-open")
    tik("Reis"); time.sleep(1); beeld("04-fotos")
    terug(); terug()
    zeker(vind("Factuur.pdf") is None, "terug klapt Download dicht")


def scrol(pakket, kop):
    """Mediaan per beeld in ms, en waar die tijd zit."""
    fasen = {}
    for i in range(16):
        sh(f"dumpsys gfxinfo {pakket} reset")
        sh("input swipe 500 1800 500 500 120" if i % 4 < 2 else "input swipe 500 500 500 1800 120"); time.sleep(0.5)
        kolommen = None
        for regel in sh(f"dumpsys gfxinfo {pakket} framestats").splitlines():
            if regel.startswith("Flags,"):
                kolommen = regel.strip(",").split(",")
            elif kolommen and re.match(r"^0,\d", regel):
                r = dict(zip(kolommen, map(int, regel.strip(",").split(","))))
                k = lambda a, b: (r[b] - r[a]) / 1e6
                for naam, w in {"totaal": k("IntendedVsync", "FrameCompleted"), "wachten": k("IntendedVsync", "HandleInputStart"), "aanraken en animatie": k("HandleInputStart", "PerformTraversalsStart"),
                                "opmaken": k("PerformTraversalsStart", "DrawStart"), "tekenen": k("DrawStart", "SyncQueued"), "tekendraad": k("SyncStart", "FrameCompleted")}.items():
                    fasen.setdefault(naam, []).append(w)
    print(f"{kop} ({len(fasen.get('totaal', []))} beelden):", ", ".join(f"{n} {sorted(w)[len(w) // 2]:.1f}" for n, w in fasen.items()), "ms")


def veel():
    tik("Download"); sh("logcat -c"); tik("Veel"); time.sleep(3)
    regel = re.findall(r"map geopend in \d+ ms", sh("logcat -d -s LTC"))
    print("10.000 bestanden:", regel)
    zeker(bool(regel) and int(re.findall(r"\d+", regel[-1])[0]) < 3000, "10.000 bestanden open binnen 3 s op deze langzame telefoon")
    beeld("05-veel")
    scrol(PKG, "scrollen")
    sh("am start -W -a android.settings.SETTINGS"); time.sleep(2)
    scrol("com.android.settings", "ter vergelijking, Instellingen van Android")
    start()
    for _ in range(14):
        sh("input swipe 500 500 500 1900 80")
    time.sleep(1.5); terug(); terug()


def verplaatsen():
    # paneel B naar Documents
    tik("Paneel B", True); time.sleep(0.6); tik("Documents"); beeld("06-paneel-b")
    tik("Paneel A", True); time.sleep(0.6); tik("Download")
    rij("Factuur.pdf kiezen"); rij("Notities.txt kiezen"); beeld("07-gekozen")
    tik("Verplaats"); time.sleep(1); beeld("08-doel")
    wacht("Verplaats naar Documents")
    zeker(True, "knop noemt de doelmap")
    tik("Verplaats naar Documents"); time.sleep(1); beeld("09-conflict")
    zeker(lees("Download/Notities.txt") == "nieuw Notities.txt", "er gebeurt niets vóór het antwoord")
    tik("Overschrijf"); tik("Ga door"); time.sleep(2); beeld("10-verplaatst")
    zeker(lees("Documents/Notities.txt") == "nieuw Notities.txt" and not is_er("Download/Notities.txt"), "Notities verplaatst")
    zeker(lees("Documents/Factuur.pdf") == "nieuw Factuur.pdf" and not is_er("Download/Factuur.pdf"), "Factuur overschreven")
    zeker("oud Factuur.pdf" in sh(f"cat {S}/.LTC-Prullenbak/items/*/inhoud"), "oude Factuur ligt in de prullenbak")
    zeker(vind("Notities.txt") is None, "lijst is meteen bijgewerkt")
    stop(); start()
    zeker(vind("Paneel A, Download") is not None and vind("Paneel B, Documents") is not None, "beide panelen staan na afsluiten nog op hun map")
    zeker(vind("Lied.mp3") is not None, "de lijst staat weer waar je was")


def verwijderen():
    rij("Lied.mp3 kiezen"); tik("Verwijder"); time.sleep(1)
    rij("Pakket.zip kiezen"); tik("Verwijder"); time.sleep(1); beeld("11-verwijderd")
    zeker(not is_er("Download/Lied.mp3") and not is_er("Download/Pakket.zip"), "twee keer verwijderd")
    tik("Terugzetten"); time.sleep(1.5)
    zeker(lees("Download/Lied.mp3") == "nieuw Lied.mp3" and is_er("Download/Pakket.zip"), "beide in één keer teruggezet")
    tik("Prullenbak"); time.sleep(1); beeld("12-prullenbak")
    tik("Factuur.pdf"); tik("Zet terug"); time.sleep(1.5); terug()
    zeker(lees("Documents/Factuur (2).pdf") == "oud Factuur.pdf", "bezet: teruggezet met een nummer ernaast")


def uitpakken():
    rij("Pakket.zip"); time.sleep(1); beeld("13-zip")
    tik("Uitpakken in Download"); time.sleep(1.5)
    zeker(lees("Download/Pakket/map/diep.txt") == "diep", "zip uitgepakt")


def nieuwe_map():
    tik("Nieuwe map"); sh("input text Zomer"); time.sleep(0.5); beeld("14-nieuwe-map"); tik("Maken"); time.sleep(1)
    zeker(is_er("Download/Zomer"), "map gemaakt")
    rij("Zomer kiezen"); tik("Meer"); beeld("15-meer"); tik("Hernoemen"); time.sleep(0.5)
    sh("input text Winter"); tik("Hernoem"); time.sleep(1)
    zeker(is_er("Download/Winter") and not is_er("Download/Zomer"), "map hernoemd")
    rij("Winter kiezen"); tik("Meer"); tik("Bij favorieten"); time.sleep(0.5)
    tik("Favorieten"); beeld("16-favorieten"); zeker(vind("Winter") is not None, "favoriet staat erin"); tik("Mappen")


def fotolijst():
    def rijen(map_):
        return len(re.findall(re.escape(map_), sh("content query --uri content://media/external/images/media --projection _data")))
    voor = rijen("Download/Reis/")
    rij("Reis kiezen"); tik("Verplaats"); time.sleep(1); tik("Verplaats naar Documents"); time.sleep(5)
    na_oud, na_nieuw = rijen("Download/Reis/"), rijen("Documents/Reis/")
    print("fotolijst van Android:", voor, "->", na_oud, "oud en", na_nieuw, "nieuw")
    zeker(voor == 6 and na_oud == 0 and na_nieuw == 6, "Android (en dus LTC Galerij) ziet de verplaatste foto's")


def zoeken():
    tik("Zoeken"); sh("input text zee3"); time.sleep(3); beeld("17-zoeken")
    zeker(vind("zee3.jpg") is not None, "zoeken vindt zee3.jpg")
    tik("Toon in map"); time.sleep(1.5); beeld("18-toon-in-map")
    zeker(vind("laptop", True) is not None, "fotomap laat de laptopregel zien")


def kleurrijk():
    """Is er echt beeld? Het testbeeld heeft felle kleuren; de bediening niet."""
    b = Image.open(io.BytesIO(adb("exec-out", "screencap", "-p", binair=True))).convert("RGB").resize((96, 96))
    fel = sum(max(p) - min(p) > 120 for p in b.get_flattened_data()) / 96 / 96
    return fel


def tijden():
    return [int(m) * 60 + int(s) for m, s in re.findall(r'text="(\d+):(\d\d)"', boom())]


def downloads():
    tik("Downloads"); time.sleep(1.5); beeld("30-downloads")
    zeker(vind("Vandaag") is not None, "downloads staan per dag")
    tik("Documenten"); time.sleep(1); beeld("31-downloads-documenten")
    zeker(vind("Oud verslag.pdf") is not None and vind("Januari 2026") is not None and vind("Proefvideo.mp4") is None, "filter toont alleen documenten, met de maand erboven")
    sh(f"echo nieuw > {S}/Download/Vers.txt"); time.sleep(3)
    zeker(vind("Vers.txt") is not None, "een nieuwe download verschijnt vanzelf")
    tik("Oud verslag.pdf kiezen"); beeld("32-downloads-gekozen"); tik("Verwijder"); time.sleep(1)
    zeker(not is_er("Download/Oud verslag.pdf") and vind("Oud verslag.pdf") is None, "verwijderen vanuit downloads")
    tik("Terugzetten"); time.sleep(2)
    zeker(lees("Download/Oud verslag.pdf") == "oud" and vind("Oud verslag.pdf") is not None, "teruggezet vanuit downloads")
    tik("Alles"); tik("Grootste"); time.sleep(1); beeld("33-downloads-grootste")
    a, b = vind("film.mp4"), vind("Proefvideo.mp4")
    zeker(a and b and a[1] < b[1], "grootste eerst"); tik("Nieuwste")


def draaistand():
    return " ".join(sh("dumpsys window displays | grep -oE 'mUserRotation=[A-Z_0-9]+|mRotation=[A-Z_0-9]+|mLastOrientation=[-0-9]+|mUserRotationMode=[A-Z_]+' | sort -u").split())


def uit_de_video():
    # uiautomator zet de vergrendelde stand op liggend als het tijdens een liggende video kijkt
    sh("settings put system user_rotation 0"); terug(); t = time.time()
    while time.time() - t < 6 and "mRotation=ROTATION_0" not in draaistand():
        time.sleep(0.5)
    zeker("mRotation=ROTATION_0" in draaistand(), f"scherm weer rechtop na de video ({time.time() - t:.1f} s)")
    if "mRotation=ROTATION_0" not in draaistand():
        beeld("49-blijft-liggen"); print(draaistand(), sh("dumpsys window displays | grep -iE 'Deferred|mCurrentFocus|OrientationSource|frozen|transit' | head -20; dumpsys activity activities | grep -E 'topResumed|requestedOrientation' | head"))


def speler():
    midden = lambda: sh("input tap 1200 540")
    tik("Downloads"); tik("Video's"); beeld("40-videos"); sh("logcat -c"); rij("Proefvideo.mp4"); time.sleep(7); beeld("41-speelt")
    # de grafische software van deze nagebootste telefoon laat het beeld soms weg terwijl de app het wel aanlevert
    # (gemeten op 1 jan 2027, met beide soorten beeldvlak); daarom telt een paar keer proberen
    fel = 0
    for _ in range(4):
        fel = max(fel, kleurrijk())
        if fel > 0.3: break
        terug(); time.sleep(2); rij("Proefvideo.mp4"); time.sleep(6)
    zeker(fel > 0.3, f"video is te zien ({fel:.0%} van het scherm is fel gekleurd)")
    open("uitslag/video.txt", "w").write(sh("logcat -d | grep -iE 'exo|codec|speler|surface' | tail -150"))
    zeker("SpelerActivity" in sh("dumpsys activity activities | grep -m1 topResumedActivity"), "video opent in de eigen speler")
    midden(); time.sleep(0.8); beeld("42-bediening"); midden(); time.sleep(1)
    t = tijden(); print("tijd en duur:", t)
    zeker(len(t) == 2 and t[0] >= 2 and t[1] == 240, "video loopt echt en kan op pauze")
    tik("10 seconden vooruit"); u = tijden()
    zeker(len(u) == 2 and 8 <= u[0] - t[0] <= 12, f"10 seconden vooruit ({t[0]} -> {u[0]})")
    sh("input tap 1200 960"); time.sleep(1); u = tijden(); beeld("43-halverwege")
    zeker(len(u) == 2 and 90 <= u[0] <= 150, f"schuifbalk springt naar het midden ({u})")
    tik("Draaien"); time.sleep(2); beeld("44-gedraaid")
    b = Image.open(f"{UIT}/44-gedraaid.jpg"); zeker(b.height > b.width, "draaien zet het scherm rechtop")
    uit_de_video(); rij("Proefvideo.mp4"); time.sleep(2); beeld("45-verder")
    if vind("Afspelen") is None: sh("input tap 1200 540"); time.sleep(0.8); sh("input tap 1200 540")
    time.sleep(1); beeld("45b-verder"); v = tijden()
    zeker(len(v) == 2 and v[0] >= u[0] - 2 and vind("Vanaf het begin") is not None, f"gaat verder waar je was ({v})")
    uit_de_video(); rij("Staand.mp4"); time.sleep(4); beeld("46-staand"); terug(); time.sleep(1)
    rij("film.mp4"); time.sleep(3); beeld("47-kapot"); zeker(vind("Probeer een andere app") is not None, "kapotte video geeft uitleg"); terug(); time.sleep(1); tik("Alles")
    lijst = sh("cmd package query-activities --brief -a android.intent.action.VIEW -t video/mp4 -d content://media/external/video/media/1")
    zeker(f"{PKG}/.speler.SpelerActivity" in lijst, "andere apps kunnen de speler kiezen")
    nummer = re.search(r"_id=(\d+)", sh("content query --uri content://media/external/video/media --projection _id --where \"_display_name='Proefvideo.mp4'\""))
    sh(f"am start -W -a android.intent.action.VIEW -t video/mp4 -d content://media/external/video/media/{nummer.group(1)} -n {PKG}/nl.ltc.bestanden.speler.SpelerActivity"); time.sleep(5)
    sh("input tap 1200 540"); time.sleep(0.8); sh("input tap 1200 540"); time.sleep(1); beeld("48-van-buiten"); t = tijden()
    zeker(vind("Proefvideo.mp4") is not None and len(t) == 2 and t[0] >= 1, f"speelt een video uit een andere app ({t})"); uit_de_video(); start(); tik("Mappen")


def opslag():
    tik("Opslag"); time.sleep(6); beeld("19-opslag")
    zeker(vind("Download") is not None, "opslag gemeten"); tik("Download"); time.sleep(1); beeld("20-opslag-download"); terug(); tik("Mappen")


def instellingen():
    tik("Instellingen"); beeld("21-instellingen"); terug()


def liggend():
    sh("settings put system accelerometer_rotation 0; settings put system user_rotation 1"); time.sleep(3); beeld("22-liggend")
    zeker(vind("Paneel A", True) is not None, "liggend werkt"); sh("settings put system user_rotation 0"); time.sleep(2)


def groot(doden):
    def f():
        sh(f"rm -rf {S}/Documents/film.mp4"); stop(); start()
        rij("film.mp4 kiezen"); tik("Kopieer"); x, y = wacht("Kopieer naar Documents")
        if doden:
            # op de telefoon zelf wachten op het tijdelijke bestand, anders is de kopie al klaar
            wachter = subprocess.Popen(["adb", "shell", f"""for i in $(seq 1 2000); do
                if ls -a {S}/Documents | grep -q ltc-tmp; then kill -9 $(pidof {PKG}); ls -la {S}/Documents; exit; fi; done; echo NIETS"""], stdout=subprocess.PIPE, text=True)
            time.sleep(0.5); sh(f"input tap {x} {y}")
            tijdens = wachter.communicate(timeout=120)[0]
            print("bij het afschieten:\n" + tijdens)
            zeker("ltc-tmp" in tijdens and "film.mp4" not in tijdens, "na afschieten geen half bestand onder de echte naam")
            # vlak na het afschieten ruimt Android het oude proces nog op; een start kan dan verloren gaan
            for poging in range(1, 6):
                time.sleep(2); start()
                if vind("Paneel A", True): break
            print("app weer open bij poging", poging); time.sleep(2); beeld("23-na-afschieten")
            zeker(vind("Paneel A", True) is not None, "app opent weer na afschieten")
            zeker(sh(f"ls -a {S}/Documents | grep ltc-tmp").strip() == "", "tijdelijk bestand opgeruimd bij het openen")
            zeker(sh(f"stat -c %s {S}/Download/film.mp4").strip() == str(900 << 20), "origineel is heel")
        else:
            sh(f"input tap {x} {y}")
            t = time.time()
            # het scherm pas uit als de dienst loopt: vanaf de achtergrond mag een app er geen starten
            while not (dienst := "isForeground=true" in sh(f"dumpsys activity services {PKG}")) and time.time() - t < 4:
                pass
            sh("input keyevent 223")
            while time.time() - t < 120 and not is_er("Documents/film.mp4"):
                time.sleep(1)
            sh("input keyevent 224; wm dismiss-keyguard")
            zeker(dienst, "kopiëren loopt als zichtbare dienst")
            gelijk = sh(f"md5sum {S}/Download/film.mp4 {S}/Documents/film.mp4 | cut -c1-32 | uniq | wc -l", tijd=300).strip()
            zeker(gelijk == "1" and is_er("Documents/film.mp4"), f"900 MB gekopieerd met het scherm uit ({time.time() - t:.0f} s)")
            zeker(sh(f"ls -a {S}/Documents | grep ltc-tmp").strip() == "", "geen tijdelijk bestand over")
            start(); beeld("24-klaar")
    return f


klaarzetten()
for naam, f in [("toegang", toegang), ("bladeren", bladeren), ("veel bestanden", veel), ("verplaatsen", verplaatsen), ("verwijderen", verwijderen),
                ("zip", uitpakken), ("nieuwe map", nieuwe_map), ("fotolijst", fotolijst), ("zoeken", zoeken), ("downloads", downloads), ("speler", speler), ("opslag", opslag),
                ("instellingen", instellingen), ("liggend", liggend), ("afgeschoten 1", groot(True)), ("afgeschoten 2", groot(True)), ("afgeschoten 3", groot(True)), ("scherm uit", groot(False))]:
    if not ALLEEN or naam in ALLEEN + ["toegang"]:
        stap(naam, f)
crash = sh("logcat -d -b crash")
open("uitslag/crash.txt", "w").write(crash)
vast = [r for r in sh("logcat -d -b events -s am_anr am_crash").splitlines() if PKG in r]
zeker(not vast, "app nooit vastgelopen " + " ".join(vast)[:300])
zeker(PKG not in crash.replace("Process: " + PKG + " has been killed", ""), "geen enkele crash")
print("\nEINDE:", "alles goed" if not fouten else f"{len(fouten)} fout: " + "; ".join(fouten))
