# Kalendář widget Glass (Android 10+)

Samostatná aplikace a widget na plochu, který zobrazuje dvě nejbližší události
z kalendáře v telefonu, včetně právě probíhající události. Funguje s Google
Kalendářem i dalšími kalendáři synchronizovanými v zařízení.

## Vzhled

V aplikaci lze vybrat světlý, tmavý nebo průsvitný vzhled „iOS glass“. Průsvitný
styl je výchozí a změna se ihned použije na všech umístěných widgetech. Android
widgety nepodporují skutečné rozmazání pozadí, proto glass styl používá
poloprůhledný podklad a světlý okraj.

## Instalace APK

1. Otevřete [nejnovější sestavení](https://github.com/minetthecat/kalendar-widget-glass/releases/latest).
2. Stáhněte `kalendar-widget-glass.apk` a nainstalujte jej. Pokud Android požádá,
   povolte instalaci z neznámých zdrojů pro použitý prohlížeč nebo správce souborů.
3. Spusťte aplikaci a povolte přístup ke kalendáři.
4. Přidejte widget přes dlouhé podržení plochy → Widgety → „Nejbližší události Glass“.

Tato aplikace má vlastní identifikátor balíčku, takže ji lze nainstalovat vedle
aplikace `Kalendář widget`. APK z Actions je podepsané dočasným ladicím klíčem;
kvůli tomu je při instalaci nového sestavení potřeba předchozí verzi nejdřív odinstalovat.

## Sestavení

GitHub Actions sestaví APK po každém pushi do větve `main` a přiloží ji k vydání
`latest`. Ruční sestavení lze spustit v Actions → Build APK → Run workflow.
Lokální sestavení vyžaduje JDK 17 a Android SDK:

```sh
./gradlew assembleDebug --no-daemon
```

## Funkce

- Zobrazuje dvě nejbližší události; skryté kalendáře a odmítnuté události přeskakuje.
- Klepnutí na událost otevře její detail v kalendáři.
- Tlačítko ↻ vynutí aktualizaci.
- Aktualizuje se při změnách kalendáře, času a časového pásma, při začátku či konci
  první události a nejméně každých 30 minut.
- Oprávnění ke čtení kalendáře se vyžaduje až při spuštění aplikace.

Žádné externí knihovny ani přihlášení ke Google účtu nejsou potřeba.
