# NeoComputers (NeoForge 1.21.1, Java 21)

Fase 1: base do projeto + registro (gabinete, monitor, teclado).

    gradle wrapper --gradle-version 8.10.2   # 1ª vez, se não houver ./gradlew
    ./gradlew runData     # gera models/blockstates/loot/lang em src/generated/resources
    ./gradlew runClient
    ./gradlew build       # jar em build/libs

Pacotes: core, vm, devices, datacenter, phone, client, network, datagen.
Texturas: `python3 tools/gen_textures.py` (originais, 16x16).
