#!/usr/bin/env python3
"""Uçtan uca emülatör testi (telefon + Wear OS).

Gereksinimler:
  - Çalışan iki emülatör: Medium_Phone_API_36.1 (Telefon, tr), Wear_OS_XL_Round (İngilizce)
  - android CLI (layout/screen) ve adb PATH'te
  - Derlenmiş APK'lar: app/build/outputs/apk/debug/app-debug.apk, wear/build/outputs/apk/debug/wear-debug.apk

Kullanım:
  python3 scripts/e2e_test.py [--phone emulator-5554] [--wear emulator-5556]
                             [--skip-wear] [--artifacts build/e2e]
"""

import argparse
import json
import os
import re
import subprocess
import sys
import time
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
APP_APK = ROOT / "app/build/outputs/apk/debug/app-debug.apk"
WEAR_APK = ROOT / "wear/build/outputs/apk/debug/wear-debug.apk"


class Device:
    def __init__(self, serial: str, name: str):
        self.serial = serial
        self.name = name

    def adb(self, *args, timeout=30, check=False):
        cmd = ["adb", "-s", self.serial, *map(str, args)]
        result = subprocess.run(cmd, capture_output=True, text=True, errors="replace", timeout=timeout)
        if check and result.returncode != 0:
            raise RuntimeError(f"{self.name} adb failed: {' '.join(cmd)}\n{result.stderr}")
        return result.stdout

    def shell(self, cmd: str, timeout=30):
        return self.adb("shell", cmd, timeout=timeout)

    def layout(self):
        for attempt in range(3):
            result = subprocess.run(
                ["android", "layout", "--device", self.serial, "--flat"],
                capture_output=True, text=True, errors="replace", timeout=60
            )
            out = result.stdout
            start = out.find("[")
            if result.returncode == 0 and start != -1:
                try:
                    return json.loads(out[start:])
                except json.JSONDecodeError:
                    pass
            time.sleep(1.0)
        raise RuntimeError(f"{self.name}: layout alınamadı\n{result.stdout[-500:]}\n{result.stderr[-500:]}")

    @staticmethod
    def _center(node):
        m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", node.get("center", "[]"))
        if m:
            return int(m.group(1)), int(m.group(2))
        m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", node.get("bounds", ""))
        if m:
            x1, y1, x2, y2 = map(int, m.groups())
            return (x1 + x2) // 2, (y1 + y2) // 2
        return None

    @staticmethod
    def _top(node):
        m = re.match(r"\[(\d+),(\d+)\]", node.get("bounds", ""))
        return int(m.group(2)) if m else 0

    def find_all(self, text=None, desc=None, contains=False):
        nodes = self.layout()
        matches = []
        for node in nodes:
            t = node.get("text", "")
            d = node.get("content-desc", "")
            if text is not None:
                ok = (text in t) if contains else (t == text)
                if not ok:
                    continue
            if desc is not None:
                ok = (desc in d) if contains else (d == desc)
                if not ok:
                    continue
            matches.append(node)
        return matches

    def has_text(self, text=None, desc=None, contains=False):
        return len(self.find_all(text=text, desc=desc, contains=contains)) > 0

    def wait_for(self, text=None, desc=None, contains=False, timeout=15.0, desc_contains=False):
        deadline = time.time() + timeout
        while time.time() < deadline:
            try:
                if self.has_text(text=text, desc=desc, contains=contains):
                    return True
                if desc_contains and desc and any(desc in n.get("content-desc", "") for n in self.layout()):
                    return True
            except Exception:
                pass
            time.sleep(0.5)
        return False

    def tap_node(self, node):
        center = self._center(node)
        if center is None:
            raise RuntimeError(f"{self.name}: node merkezi yok: {node}")
        self.adb("shell", "input", "tap", center[0], center[1])
        time.sleep(0.6)

    def tap(self, text=None, desc=None, contains=False, near_bottom=False, index=0, timeout=10.0):
        deadline = time.time() + timeout
        last_err = None
        while time.time() < deadline:
            try:
                nodes = self.find_all(text=text, desc=desc, contains=contains)
                if nodes:
                    nodes = sorted(nodes, key=self._top)
                    node = nodes[-1 - index] if near_bottom else nodes[min(index, len(nodes) - 1)]
                    self.tap_node(node)
                    return node
            except Exception as e:
                last_err = e
            time.sleep(0.4)
        raise AssertionError(f"{self.name}: tıklanacak öğe bulunamadı text={text!r} desc={desc!r} ({last_err})")

    def scroll_to(self, text=None, desc=None, contains=False, max_swipes=6):
        def present():
            return len(self.find_all(text=text, desc=desc, contains=contains)) > 0
        if present():
            return
        for _ in range(max_swipes):
            self.swipe(540, 1850, 540, 800, 250)
            if present():
                return
        for _ in range(max_swipes + 4):
            self.swipe(540, 800, 540, 1850, 250)
            if present():
                return
        raise AssertionError(f"{self.name}: kaydırma sonrası bulunamadı text={text!r} desc={desc!r}")

    def tap_containing_card(self, text: str):
        nodes = self.layout()
        text_nodes = [n for n in nodes if text in n.get("text", "")]
        if not text_nodes:
            raise AssertionError(f"{self.name}: metin yok: {text!r}")
        point = self._center(text_nodes[0])
        candidates = []
        for n in nodes:
            if "CLICKABLE" not in n.get("interactions", []):
                continue
            m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", n.get("bounds", ""))
            if not m:
                continue
            x1, y1, x2, y2 = map(int, m.groups())
            if x1 <= point[0] <= x2 and y1 <= point[1] <= y2:
                candidates.append(((x2 - x1) * (y2 - y1), n))
        target = min(candidates, key=lambda item: item[0])[1] if candidates else text_nodes[0]
        self.tap_node(target)

    def tap_text_center(self, text: str):
        nodes = self.find_all(text=text)
        if not nodes:
            raise AssertionError(f"{self.name}: metin yok: {text!r}")
        node = nodes[0]
        center = self._center(node)
        self.adb("shell", "input", "tap", center[0], center[1])
        time.sleep(0.5)

    def swipe(self, x1, y1, x2, y2, duration=300):
        self.adb("shell", "input", "swipe", x1, y1, x2, y2, duration)
        time.sleep(0.6)

    def scroll_down(self, max_swipes=4):
        for _ in range(max_swipes):
            self.swipe(540, 1850, 540, 900, 250)

    def scroll_up(self, max_swipes=4):
        for _ in range(max_swipes):
            self.swipe(540, 900, 540, 1850, 250)

    def key(self, keycode):
        self.adb("shell", "input", "keyevent", keycode)
        time.sleep(0.5)

    def screenshot(self, outdir: Path, name: str):
        outdir.mkdir(parents=True, exist_ok=True)
        path = outdir / f"{self.name}_{name}.png"
        data = subprocess.run(
            ["adb", "-s", self.serial, "exec-out", "screencap", "-p"],
            capture_output=True, timeout=30
        ).stdout
        path.write_bytes(data)
        return path

    def clear_logcat(self):
        self.adb("logcat", "-c")

    def fatal_logs(self):
        out = self.adb("logcat", "-d", "-t", "500")
        lines = [line for line in out.splitlines() if "FATAL EXCEPTION" in line or "AndroidRuntime" in line and "FATAL" in line]
        return lines


class TestRunner:
    def __init__(self, artifacts: Path):
        self.artifacts = artifacts
        self.results = []

    def step(self, name, fn):
        start = time.time()
        try:
            fn()
            self.results.append((name, True, ""))
            print(f"  ✅ {name} ({time.time() - start:.1f}s)")
        except Exception as e:
            self.results.append((name, False, str(e)))
            print(f"  ❌ {name}: {e}")

    def summary(self):
        passed = sum(1 for _, ok, _ in self.results if ok)
        failed = len(self.results) - passed
        print(f"\nSonuç: {passed} geçti, {failed} başarısız")
        for name, ok, err in self.results:
            if not ok:
                print(f"  - {name}: {err}")
        return 0 if failed == 0 else 1


def install_apks(phone: Device, wear: Device, skip_wear: bool, keep_state: bool = False):
    print("📦 APK kurulumu")
    if not APP_APK.exists():
        raise SystemExit(f"APK yok: {APP_APK}")
    res = subprocess.run(["adb", "-s", phone.serial, "install", "-r", str(APP_APK)], capture_output=True, text=True, errors="replace")
    if res.returncode != 0:
        raise SystemExit(f"Telefon APK kurulamadı: {res.stderr}\n{res.stdout}")
    if not skip_wear:
        if not WEAR_APK.exists():
            raise SystemExit(f"Wear APK yok: {WEAR_APK}")
        res = subprocess.run(["adb", "-s", wear.serial, "install", "-r", str(WEAR_APK)], capture_output=True, text=True, errors="replace")
        if res.returncode != 0:
            raise SystemExit(f"Wear APK kurulamadı: {res.stderr}\n{res.stdout}")
    if not keep_state:
        phone.shell("pm clear co.gorkem.namaz")
        if not skip_wear:
            wear.shell("pm clear co.gorkem.namaz")
    phone.shell("settings put secure stylus_handwriting_enabled 0")
    phone.shell("pm grant co.gorkem.namaz android.permission.POST_NOTIFICATIONS")
    phone.shell("pm grant co.gorkem.namaz android.permission.ACCESS_FINE_LOCATION")
    phone.shell("pm grant co.gorkem.namaz android.permission.ACCESS_COARSE_LOCATION")
    if not skip_wear:
        wear.shell("pm grant co.gorkem.namaz android.permission.ACCESS_FINE_LOCATION")
        wear.shell("pm grant co.gorkem.namaz android.permission.ACCESS_COARSE_LOCATION")


def launch_phone(phone: Device):
    phone.shell("cmd connectivity airplane-mode disable")
    phone.shell("am force-stop co.gorkem.namaz")
    phone.shell("am start -n co.gorkem.namaz/.MainActivity")
    time.sleep(3)


def dismiss_phone_dialogs(phone: Device):
    for label in ["Şimdilik Geç", "Kapat", "İzin Ver"]:
        try:
            nodes = phone.find_all(text=label)
            if nodes:
                phone.tap_node(nodes[0])
        except Exception:
            pass


def phone_flow(phone: Device, runner: TestRunner):
    print("\n📱 Telefon E2E")

    def home_ready():
        phone.wait_for(text="Vakitler", timeout=15)
        dismiss_phone_dialogs(phone)
        assert phone.wait_for(contains="Vakitler"), "Vakitler ekranı açılmadı"
        assert phone.has_text(contains="İmsak") or phone.has_text(contains="Öğle"), "Vakit listesi yok"

    runner.step("Vakitler ekranı ve vakit listesi açılır", home_ready)

    def hero_check():
        assert phone.has_text(contains="Aladhan") or phone.has_text(contains="Diyanet"), "Kaynak çipi görünmüyor"
        assert phone.has_text(contains="Sıradaki Vakit"), "Sıradaki vakit başlığı yok"
        phone.screenshot(runner.artifacts, "01_home")
    runner.step("Hero + kaynak çipi görünür", hero_check)

    def tesbihat_flow():
        phone.tap(text="Tesbihat", near_bottom=True)
        assert phone.wait_for(text="Namaz Tesbihatı", timeout=8), "Tesbihat ekranı açılmadı"
        assert phone.has_text(text="Zikirmatik"), "Zikirmatik sekmesi yok"
        phone.tap(text="Zikirmatik")
        assert phone.wait_for(text="Saymak için dokun", timeout=8), "Serbest sayaç açılmadı"
        assert phone.has_text(text="Serbest Sayaç"), "Serbest sayaç başlığı yok"
        phone.tap(text="Serbest Sayaç")
        assert phone.wait_for(text="Zikirlerim", timeout=5), "Zikirlerim sayfası açılmadı"
        assert phone.has_text(contains="Sübhanallah"), "Kayıtlı zikirler yok"
        phone.screenshot(runner.artifacts, "02_tesbihat")
        phone.key("4")
    runner.step("Tesbihat sekmesi + serbest sayaç", tesbihat_flow)

    def kaza_flow():
        phone.tap(text="Kaza", near_bottom=True)
        assert phone.wait_for(text="Toplam Kaza Borcu", timeout=8), "Kaza ekranı açılmadı"
        assert phone.has_text(text="Borç Hesapla"), "Borç Hesapla butonu yok"
        count_plus = len(phone.find_all(desc="Borcu Artır"))
        assert count_plus >= 5, f"5 vakit artır butonu bekleniyordu, {count_plus} bulundu"
        phone.tap(desc="Borcu Artır", index=0)
        assert phone.wait_for(text="Geri Al", timeout=5), "Geri Al snackbar'ı çıkmadı"
        phone.screenshot(runner.artifacts, "03_kaza")
        phone.tap(text="Geri Al")
        time.sleep(0.6)
        phone.tap(text="Borç Hesapla")
        assert phone.wait_for(text="Kaç yıldır?", timeout=5), "Borç hesaplama sheet'i açılmadı"
        phone.tap(text="Kaç yıldır?")
        phone.shell("input text 1")
        assert phone.wait_for(text="Kaç yıldır?", timeout=3)
        assert phone.wait_for(contains="Her vakit için öneri: 365", timeout=5), "365 önerisi hesaplanmadı"
        phone.screenshot(runner.artifacts, "04_kaza_hesap")
        phone.key("4")
        phone.tap(text="İptal")
    runner.step("Kaza: artır/geri al + borç hesaplama", kaza_flow)

    def qibla_and_calendar():
        phone.tap(text="Kıble", near_bottom=True)
        assert phone.wait_for(text="Kıble", timeout=6), "Kıble ekranı açılmadı"
        phone.tap(text="Vakitler", near_bottom=True)
        assert phone.wait_for(text="Vakitler", timeout=6)
        phone.tap(desc="Takvim")
        assert phone.wait_for(text="Aylık Takvim", timeout=8), "Takvim açılmadı"
        phone.screenshot(runner.artifacts, "05_takvim")
        phone.tap(desc="Geri")
        assert phone.wait_for(text="Vakitler", timeout=8), "Takvimden geri dönülemedi"
    runner.step("Kıble + Takvim + geri navigasyon", qibla_and_calendar)

    def settings_notifications():
        phone.tap(desc="Ayarlar")
        assert phone.wait_for(text="Ayarlar", timeout=8), "Ayarlar açılmadı"
        phone.scroll_to(text="Sistem Sağlığı")
        phone.screenshot(runner.artifacts, "06a_ayarlar_saglik")
        phone.tap(desc="Geri")
        assert phone.wait_for(text="Vakitler", timeout=8)
        phone.tap(desc="Ayarlar")
        assert phone.wait_for(text="Ayarlar", timeout=8)
        if not phone.has_text(text="Sürekli geri sayım bildirimi"):
            try:
                phone.scroll_to(text="Sürekli geri sayım bildirimi", max_swipes=3)
            except AssertionError:
                phone.scroll_to(text="Bildirimleri Aç")
                phone.tap(text="Bildirimleri Aç")
                phone.scroll_to(text="Sürekli geri sayım bildirimi")
            assert phone.has_text(text="Sürekli geri sayım bildirimi"), "Bildirim ayarları açılmadı"
        phone.tap(text="Sürekli geri sayım bildirimi")
        time.sleep(1.2)
        dump = phone.shell("dumpsys notification --noredact")
        assert "namaz_ongoing_countdown" in dump or "Sıradaki Vakit" in dump, "Sürekli bildirim oluşmadı"
        phone.screenshot(runner.artifacts, "06_ayarlar")
        phone.tap(text="Sürekli geri sayım bildirimi")
        time.sleep(0.8)
        phone.scroll_to(text="Alarmı Test Et")
        phone.tap(text="Alarmı Test Et")
        assert phone.wait_for(text="Vakit Geldi", timeout=8), "Tam ekran alarm açılmadı"
        phone.screenshot(runner.artifacts, "07_alarm")
        phone.tap(text="Durdur")
        assert phone.wait_for(text="Ayarlar", timeout=8), "Alarmdan Ayarlar'a dönülemedi"
        phone.scroll_to(text="Yedeği Dışa Aktar")
        assert phone.has_text(text="Yedeği Geri Yükle"), "Yedek geri yükleme butonu yok"
        phone.screenshot(runner.artifacts, "07b_ayarlar_yedek")
        phone.scroll_to(text="İkamet sayacı")
        phone.tap(text="İkamet sayacı")
        assert phone.wait_for(text="İkamet süresi", timeout=5), "İkamet süresi seçenekleri açılmadı"
        phone.screenshot(runner.artifacts, "07c_iqamah")
        phone.scroll_to(text="Uyarı modu")
        assert phone.wait_for(text="Namaz vaktinde sessize al", timeout=6), "Uyarı modu / sessize alma ayarları yok"
        phone.screenshot(runner.artifacts, "07d_uyari_modu")
        phone.scroll_to(text="Hicri takvim")
        assert phone.wait_for(text="Hicri tarihi ±3 gün kaydırabilirsiniz", timeout=6), "Hicri takvim düzeltmesi yok"
        phone.screenshot(runner.artifacts, "07e_hicri")
    runner.step("Ayarlar: sürekli bildirim + tam ekran test alarmı", settings_notifications)

    def offline_mode():
        phone.scroll_to(text="Diyanet Çevrimdışı")
        phone.tap(text="Diyanet Çevrimdışı")
        time.sleep(0.5)
        phone.tap(desc="Geri")
        assert phone.wait_for(text="Vakitler", timeout=8)
        assert phone.wait_for(contains="Diyanet • çevrimdışı", timeout=10), "Çevrimdışı kaynak çipi yok"
        assert phone.wait_for(contains="İkamet:", timeout=8), "Hero'da ikamet saati görünmedi"
        phone.screenshot(runner.artifacts, "08_offline_kaynak")
        phone.tap(desc="Ayarlar")
        assert phone.wait_for(text="Ayarlar", timeout=8)
        phone.scroll_to(text="Aladhan API")
        phone.tap(text="Aladhan API")
        phone.tap(desc="Geri")
        assert phone.wait_for(contains="Aladhan • çevrimdışı yedekli", timeout=10)
    runner.step("Veri kaynağı: Diyanet Çevrimdışı ↔ Aladhan", offline_mode)

    def offline_fallback():
        phone.shell("cmd connectivity airplane-mode enable")
        time.sleep(1)
        phone.shell("am force-stop co.gorkem.namaz")
        phone.shell("am start -n co.gorkem.namaz/.MainActivity")
        time.sleep(4)
        dismiss_phone_dialogs(phone)
        assert phone.wait_for(text="Vakitler", timeout=12), "Uçak modunda Vakitler açılmadı"
        assert phone.has_text(contains="İmsak") or phone.has_text(contains="Öğle"), "Uçak modunda vakitler gelmedi"
        phone.screenshot(runner.artifacts, "09_ucak_modu")
        phone.shell("cmd connectivity airplane-mode disable")
        time.sleep(1)
    runner.step("Uçak modu: Aladhan → offline yedek çalışır", offline_fallback)

    def city_search():
        phone.scroll_down()
        assert phone.wait_for(text="Yenile", timeout=5), "Yenile butonu görünür değil"
        phone.tap(text="Yenile")
        time.sleep(0.8)
        phone.scroll_up()
        phone.adb("shell", "input", "tap", "240", "320")
        assert phone.wait_for(text="Konum Seç", timeout=8) or phone.wait_for(desc="Sürükleme tutamacı", timeout=3), "Konum seçici açılmadı"
        time.sleep(0.4)
        layout = phone.layout()
        edit = [n for n in layout if "EditText" in n.get("class", "")]
        assert edit, "Arama alanı bulunamadı"
        center = phone._center(edit[0])
        phone.adb("shell", "input", "tap", center[0], center[1])
        time.sleep(0.6)
        try:
            if phone.has_text(text="Try out your stylus") or phone.has_text(contains="stylus"):
                phone.tap(text="Cancel")
                time.sleep(0.5)
                center = phone._center(edit[0])
                phone.adb("shell", "input", "tap", center[0], center[1])
                time.sleep(0.3)
        except Exception:
            pass
        phone.adb("shell", "input", "keyevent", "123")
        for _ in range(12):
            phone.adb("shell", "input", "keyevent", "67")
        time.sleep(0.2)
        phone.adb("shell", "input", "text", "silivri")
        deadline = time.time() + 8
        found = False
        while time.time() < deadline:
            try:
                if phone.has_text(contains="Silivri"):
                    found = True
                    break
            except Exception:
                pass
            time.sleep(0.5)
        assert found, "Silivri arama sonucu bulunamadı"
        phone.screenshot(runner.artifacts, "10_sehir_arama")
        phone.key("4")
        time.sleep(0.3)
        phone.tap_containing_card("Silivri")
        assert phone.wait_for(text="Vakitler", timeout=8), "Konum seçilemedi"
        assert phone.wait_for(contains="İstanbul - Silivri", timeout=10), "Seçilen konum Vakitler'e yansımadı"
        phone.screenshot(runner.artifacts, "11_silivri")
    runner.step("Şehir arama + seçim (çevrimdışı TR ilçe)", city_search)

    def qibla_solar():
        phone.tap(text="Kıble", near_bottom=True)
        assert phone.wait_for(text="Kıble", timeout=6)
        deadline = time.time() + 10
        found = False
        while time.time() < deadline:
            try:
                if phone.has_text(contains="Güneş yönü") or phone.has_text(text="Güneşle Kıble"):
                    found = True
                    break
            except Exception:
                pass
            time.sleep(0.5)
        assert found, "Kıble güneş yönlendirmesi görünmedi"
        phone.screenshot(runner.artifacts, "12_kible_gunes")
    runner.step("Kıble güneş yönlendirmesi", qibla_solar)

    def no_crash():
        logs = phone.fatal_logs()
        assert not logs, f"FATAL log: {logs[:2]}"
    runner.step("Logcat: FATAL yok", no_crash)


def wear_flow(wear: Device, runner: TestRunner):
    print("\n⌚ Wear OS E2E")

    def launch_home():
        wear.shell("am force-stop co.gorkem.namaz")
        wear.shell("am start -n co.gorkem.namaz/.wear.MainActivity")
        time.sleep(3)
        assert wear.wait_for(text="Istanbul", timeout=12) or wear.wait_for(text="İstanbul", timeout=3), "Wear ana ekran açılmadı"
        assert wear.wait_for(text="Fajr", timeout=8) or wear.wait_for(text="İmsak", timeout=3), "Vakit satırları yok"
        wear.screenshot(runner.artifacts, "w01_home")
    runner.step("Wear ana ekran + offline vakitler", launch_home)

    def qada_deeplink():
        wear.shell("am force-stop co.gorkem.namaz")
        wear.shell("am start -n co.gorkem.namaz/.wear.MainActivity --es open_route qada")
        time.sleep(2.5)
        assert wear.wait_for(text="Total Qada Debt", timeout=8) or wear.wait_for(text="Toplam Kaza Borcu", timeout=3), "Kaza ekranı açılmadı"
        wear.screenshot(runner.artifacts, "w02_qada")
    runner.step("Wear Kaza deep link açılışı", qada_deeplink)

    def qada_decrement():
        before_nodes = wear.layout()
        plus = [n for n in before_nodes if n.get("content-desc", "") in ("Increase debt", "Borcu artır")]
        assert plus, "Wear + butonu bulunamadı"
        wear.tap_node(plus[0])
        time.sleep(0.6)
        after_nodes = wear.layout()
        total_before = _wear_total(before_nodes)
        total_after = _wear_total(after_nodes)
        assert total_after != total_before, f"Wear kaza toplamı değişmedi ({total_before} → {total_after})"
        wear.screenshot(runner.artifacts, "w03_qada_artti")
        minus = [n for n in after_nodes if n.get("content-desc", "") in ("Decrease debt", "Borcu azalt") and "enabled" not in n.get("state", [])]
        if not minus:
            minus = [n for n in after_nodes if n.get("content-desc", "") in ("Decrease debt", "Borcu azalt")]
        if minus:
            wear.tap_node(minus[0])
            time.sleep(0.5)
            restored = _wear_total(wear.layout())
            assert restored == total_before, f"Wear - geri almadı ({restored} != {total_before})"
    runner.step("Wear Kaza +/- ve toplam güncelleme", qada_decrement)

    def qada_persist():
        wear.shell("am force-stop co.gorkem.namaz")
        wear.shell("am start -n co.gorkem.namaz/.wear.MainActivity --es open_route qada")
        time.sleep(2.5)
        assert wear.wait_for(text="Total Qada Debt", timeout=8) or wear.wait_for(text="Toplam Kaza Borcu", timeout=3)
        assert len(wear.layout()) > 0
    runner.step("Wear Kaza ekranı yeniden açılış", qada_persist)

    def wear_no_crash():
        logs = wear.fatal_logs()
        assert not logs, f"Wear FATAL log: {logs[:2]}"
    runner.step("Wear logcat: FATAL yok", wear_no_crash)


def _wear_total(nodes):
    # "Total Qada Debt" başlığından hemen sonra gelen sayısal metni bul
    sorted_nodes = sorted(nodes, key=Device._top)
    seen_title = False
    for n in sorted_nodes:
        t = n.get("text", "")
        if t in ("Total Qada Debt", "Toplam Kaza Borcu"):
            seen_title = True
            continue
        if seen_title and re.fullmatch(r"\d+", t):
            return int(t)
    return None


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--phone", default="emulator-5554")
    parser.add_argument("--wear", default="emulator-5556")
    parser.add_argument("--skip-wear", action="store_true")
    parser.add_argument("--skip-install", action="store_true")
    parser.add_argument("--keep-state", action="store_true")
    parser.add_argument("--artifacts", default=str(ROOT / "build/e2e"))
    args = parser.parse_args()

    artifacts = Path(args.artifacts)
    phone = Device(args.phone, "phone")
    wear = Device(args.wear, "wear")

    if not args.skip_install:
        install_apks(phone, wear, args.skip_wear, args.keep_state)

    launch_phone(phone)
    runner = TestRunner(artifacts)
    phone.clear_logcat()
    phone_flow(phone, runner)
    if not args.skip_wear:
        wear.clear_logcat()
        wear_flow(wear, runner)
    sys.exit(runner.summary())


if __name__ == "__main__":
    main()
