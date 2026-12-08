#!/bin/sh
# rode na raiz do repositorio depois de copiar o zip por cima
rm -f src/main/java/com/neocomputers/datacenter/DataCenterBlock.java src/main/java/com/neocomputers/datacenter/DataCenterBlockEntity.java src/main/java/com/neocomputers/datacenter/DataCenterEvents.java
R=src/main/resources/assets/neocomputers
rm -f $R/blockstates/data_center.json $R/models/block/data_center.json $R/models/block/data_center_door_closed.json $R/models/block/data_center_door_open.json $R/models/item/data_center.json
rm -f $R/textures/block/chair_fabric.png $R/textures/block/chair_metal.png $R/textures/block/fiber_optic_cable.png $R/textures/block/printer_side.png $R/textures/block/printer_top.png $R/textures/block/router_side.png $R/textures/block/router_top.png
