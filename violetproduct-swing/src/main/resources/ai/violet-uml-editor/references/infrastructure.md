# IT & network architecture (Architecture IT & Réseau)

## Modeling

- **Icons** (`shapeNode`): servers and workstations, network (router, switch, firewall, access point, load balancer, internet...), audiovisual and telephony, cloud services (generic, no vendor logo), applications (web app, service, container, database, queue, API gateway, cache...). The name (`text`) is drawn below the icon.
- Group by zone (LAN, DMZ, cloud region, site) with grouping areas (`containerNode`, dashed for a logical zone) behind the icons.
- Links: generic **Line** preset for physical / network links, **Arrow** for a data flow (label it: protocol, port), dotted for a VPN or logical link; `borderWidth` 2-3 for a backbone.
- **Datacenter racks** (section *Datacenter*): `rackNode` (shape `Datacenter: Rack`, 42 U, 360 px wide, (42 + 3) x 30 = 1350 px high) holding `rackEquipmentNode`s (servers 1U / 2U / 4U, `Datacenter: Switch`, `Datacenter: Router`, `Datacenter: Firewall`, storage, patch panels, PDU, UPS...). Place each equipment at **x = rack x + 20**, **y = rack y + 60 + 30 x (first unit used, counted from 0 at the top)**; units must not overlap (a 2U server takes two slots). Equipment stays top-level (lying on the rack is enough). Name in `text`, drawn right of the equipment. Keep the defaults of the tools: `units`, `ports`, `uplinks` written in the file are **not** applied to the drawing (only the application redraws them), so choose the tool with the right height instead.

## Layout

Left to right from the outside (internet) to the inside (data), 160-200 px between icons.

## Shapes, in short (all shape diagrams)

- Write `<shapeNode shape="Process">` with the **shape name** of the table below (English or French); the build copies the drawing (`definition`) and the default size into the element. Without the build you must copy them yourself from `scripts/catalog.json` (`diagrams.<root>.shapes.<name>`).
- `<preferredSize width=".." height=".."/>` stretches a shape; `<rotation>` (degrees clockwise) turns it.
- Text zones: `text` is the first zone of the table, `text2`, `text3`, `text4` the next ones (a node added by the tool shows its tool name in `text`: write your own). Zones the shape lacks are ignored. Some zones are drawn outside the shape (below an icon): that is normal.
- Links between shapes are generic links (presets in references/common.md); they stop on the drawing of the shape.
- Every common element (notes, free texts, grouping areas, basic shapes) is available too.

## Example (checked in Violet)

```xml
<infrastructureDiagramGraph><nodes>
  <shapeNode shape="Internet"><location x="40" y="60"/><id value="net"/><text>Internet</text></shapeNode>
  <containerNode><location x="180" y="20"/><id value="dmz"/><preferredSize width="240" height="160"/><lineStyle name="DASHED"/><title>DMZ</title></containerNode>
  <shapeNode shape="Firewall"><location x="220" y="70"/><id value="fw"/><text>FW</text></shapeNode>
  <shapeNode shape="Load balancer"><location x="330" y="70"/><id value="proxy"/><text>proxy</text></shapeNode>
  <rackNode shape="Datacenter: Rack"><location x="560" y="20"/><id value="rack"/><text>Rack A</text></rackNode>
  <rackEquipmentNode shape="Datacenter: Switch"><location x="580" y="80"/><id value="sw"/><text>core-sw</text></rackEquipmentNode>
  <rackEquipmentNode shape="Server 1U"><location x="580" y="110"/><id value="web"/><text>web-01</text></rackEquipmentNode>
</nodes><edges>
  <genericEdge><startNode id="net"/><endNode id="fw"/><lineStyle name="SOLID"/><angleStyle name="RAW"/><startArrowHead name="NONE"/><endArrowHead name="NONE"/><bentStyle name="AUTO"/></genericEdge>
  <genericEdge><startNode id="fw"/><endNode id="proxy"/><lineStyle name="SOLID"/><angleStyle name="RAW"/><startArrowHead name="NONE"/><endArrowHead name="NONE"/><bentStyle name="AUTO"/></genericEdge>
  <genericEdge><startNode id="proxy"/><endNode id="sw"/><lineStyle name="SOLID"/><angleStyle name="RAW"/><startArrowHead name="NONE"/><endArrowHead name="NONE"/><bentStyle name="AUTO"/></genericEdge>
</edges></infrastructureDiagramGraph>
```

<!-- BEGIN GENERATED: do not edit below, see violetproduct-swing/src/test/skill/README.md -->

## Catalog of `infrastructureDiagramGraph` (generated)

- Root element: `<infrastructureDiagramGraph>`
- Menu: File > New > Software & IT > IT & network architecture  (FR: Fichier > Nouveau > Logiciel & IT > Architecture IT & Réseau)
- Preview diagram type: yes
- Side bar sections: Servers and devices / Serveurs et postes; Network / Réseau; Datacenter / Datacenter; Audiovisual and telephony / Audiovisuel et téléphonie; Cloud / Cloud; Applications / Applications

### Shapes of this diagram (`<shapeNode>`, or `<rackNode>` / `<rackEquipmentNode>` for the datacenter)

Each shape node carries its own copy of the drawing in `<definition>`; with `scripts/violet.py` just write `<shapeNode shape="Name">` and the build fills `definition` and `preferredSize` (see SKILL.md). Pins are given relative to the node's location (top left) at its default size; `dx,dy` is the direction a wire leaves the pin.

| Shape name (`shape=`) | XML tag | FR name | Section | Size | Text zones (text, text2...) | Pins |
|---|---|---|---|---|---|---|
| Server | `shapeNode` | Serveur | Servers and devices / Serveurs et postes | 40 x 60 | name | none (links stop on the outline) |
| Rack server | `shapeNode` | Serveur rack | Servers and devices / Serveurs et postes | 60 x 50 | name | none (links stop on the outline) |
| Virtual machine | `shapeNode` | Machine virtuelle | Servers and devices / Serveurs et postes | 50 x 46 | name | none (links stop on the outline) |
| Storage | `shapeNode` | Stockage | Servers and devices / Serveurs et postes | 60 x 40 | name | none (links stop on the outline) |
| Computer | `shapeNode` | Ordinateur | Servers and devices / Serveurs et postes | 60 x 50 | name | none (links stop on the outline) |
| Laptop | `shapeNode` | Portable | Servers and devices / Serveurs et postes | 64 x 44 | name | none (links stop on the outline) |
| Tablet | `shapeNode` | Tablette | Servers and devices / Serveurs et postes | 36 x 50 | name | none (links stop on the outline) |
| Smartphone | `shapeNode` | Smartphone | Servers and devices / Serveurs et postes | 26 x 46 | name | none (links stop on the outline) |
| Printer | `shapeNode` | Imprimante | Servers and devices / Serveurs et postes | 56 x 50 | name | none (links stop on the outline) |
| User | `shapeNode` | Utilisateur | Servers and devices / Serveurs et postes | 40 x 50 | name | none (links stop on the outline) |
| Switch | `shapeNode` | Switch | Network / Réseau | 100 x 30 | name | none (links stop on the outline) |
| Router | `shapeNode` | Routeur | Network / Réseau | 60 x 44 | name | none (links stop on the outline) |
| Internet box | `shapeNode` | Box internet | Network / Réseau | 60 x 36 | name | none (links stop on the outline) |
| Firewall | `shapeNode` | Pare-feu | Network / Réseau | 56 x 44 | name | none (links stop on the outline) |
| VPN gateway | `shapeNode` | Passerelle VPN | Network / Réseau | 44 x 50 | name | none (links stop on the outline) |
| Wi-Fi access point | `shapeNode` | Point d'accès Wi-Fi | Network / Réseau | 50 x 46 | name | none (links stop on the outline) |
| Internet | `shapeNode` | Internet | Network / Réseau | 50 x 50 | name | none (links stop on the outline) |
| Load balancer | `shapeNode` | Répartiteur de charge | Network / Réseau | 60 x 40 | name | none (links stop on the outline) |
| Rack | `shapeNode` | Baie | Network / Réseau | 40 x 70 | name | none (links stop on the outline) |
| Network zone | `shapeNode` | Zone réseau | Network / Réseau | 360 x 240 | name | none (links stop on the outline) |
| Datacenter: Rack | `rackNode` | Baie | Datacenter / Datacenter | 360 x 1350 | name | none (links stop on the outline) |
| Server 1U | `rackEquipmentNode` | Serveur 1U | Datacenter / Datacenter | 320 x 30 | name | (180,10); (190,10); (200,10); (210,10); (270,20); (290,20) |
| Server 2U | `rackEquipmentNode` | Serveur 2U | Datacenter / Datacenter | 320 x 60 | name | (180,10); (190,10); (200,10); (210,10); (270,50); (290,50) |
| Server 4U | `rackEquipmentNode` | Serveur 4U | Datacenter / Datacenter | 320 x 120 | name | (180,10); (190,10); (200,10); (210,10); (220,10); (230,10); (240,10); (250,10); (270,110); (290,110) |
| Datacenter: Switch | `rackEquipmentNode` | Switch | Datacenter / Datacenter | 320 x 30 | name | (40,10); (50,10); (60,10); (70,10); (80,10); (90,10); (100,10); (110,10); (120,10); (130,10); (140,10); (150,10); (160,10); (170,10); (180,10); (190,10); (200,10); (210,10); (220,10); (230,10); (240,10); (250,10); (260,10); (270,10); (280,10); (290,10); (40,20); (50,20); (60,20); (70,20); (80,20); (90,20); (100,20); (110,20); (120,20); (130,20); (140,20); (150,20); (160,20); (170,20); (180,20); (190,20); (200,20); (210,20); (220,20); (230,20); (240,20); (250,20); (260,20); (270,20); (280,20); (290,20) |
| Datacenter: Router | `rackEquipmentNode` | Routeur | Datacenter / Datacenter | 320 x 30 | name | (150,10); (160,10); (170,10); (180,10); (190,10); (200,10); (210,10); (220,10) |
| Datacenter: Firewall | `rackEquipmentNode` | Pare-feu | Datacenter / Datacenter | 320 x 30 | name | (150,10); (160,10); (170,10); (180,10); (190,10); (200,10); (210,10); (220,10) |
| Storage array | `rackEquipmentNode` | Baie de stockage | Datacenter / Datacenter | 320 x 60 | name | (230,10); (240,10); (250,10); (230,20); (270,50); (290,50) |
| Copper patch panel | `rackEquipmentNode` | Tiroir de brassage cuivre | Datacenter / Datacenter | 320 x 30 | name | (40,10); (50,10); (60,10); (70,10); (80,10); (90,10); (100,10); (110,10); (120,10); (130,10); (140,10); (150,10); (160,10); (170,10); (180,10); (190,10); (200,10); (210,10); (220,10); (230,10); (240,10); (250,10); (260,10); (270,10) |
| Fiber patch panel | `rackEquipmentNode` | Tiroir optique | Datacenter / Datacenter | 320 x 30 | name | (50,10); (70,10); (90,10); (110,10); (130,10); (150,10); (170,10); (190,10); (210,10); (230,10); (250,10); (270,10) |
| PDU | `rackEquipmentNode` | PDU | Datacenter / Datacenter | 320 x 30 | name | (80,10); (100,10); (120,10); (140,10); (160,10); (180,10); (200,10); (220,10); (40,20) |
| Vertical PDU | `rackEquipmentNode` | PDU vertical | Datacenter / Datacenter | 30 x 390 | name | (15,30); (15,60); (15,90); (15,120); (15,150); (15,180); (15,210); (15,240); (15,270); (15,300); (15,330); (15,360); (15,390) |
| UPS | `rackEquipmentNode` | Onduleur | Datacenter / Datacenter | 320 x 60 | name | (140,10); (150,10); (160,10); (170,10); (180,10); (190,10); (200,10); (210,10); (280,50) |
| KVM console | `rackEquipmentNode` | Console KVM | Datacenter / Datacenter | 320 x 30 | name | none (links stop on the outline) |
| KVM switch | `rackEquipmentNode` | Commutateur KVM | Datacenter / Datacenter | 320 x 30 | name | (150,10); (160,10); (170,10); (180,10); (190,10); (200,10); (210,10); (220,10); (280,20) |
| Cable manager | `rackEquipmentNode` | Passe-câbles | Datacenter / Datacenter | 320 x 30 | name | none (links stop on the outline) |
| Shelf | `rackEquipmentNode` | Étagère | Datacenter / Datacenter | 320 x 30 | name | none (links stop on the outline) |
| Blank panel | `rackEquipmentNode` | Obturateur | Datacenter / Datacenter | 320 x 30 | name | none (links stop on the outline) |
| Video projector | `shapeNode` | Vidéoprojecteur | Audiovisual and telephony / Audiovisuel et téléphonie | 60 x 36 | name | none (links stop on the outline) |
| Projection screen | `shapeNode` | Écran de projection | Audiovisual and telephony / Audiovisuel et téléphonie | 60 x 56 | name | none (links stop on the outline) |
| Display | `shapeNode` | Écran d'affichage | Audiovisual and telephony / Audiovisuel et téléphonie | 64 x 46 | name | none (links stop on the outline) |
| Camera | `shapeNode` | Caméra | Audiovisual and telephony / Audiovisuel et téléphonie | 60 x 36 | name | none (links stop on the outline) |
| Microphone | `shapeNode` | Microphone | Audiovisual and telephony / Audiovisuel et téléphonie | 30 x 56 | name | none (links stop on the outline) |
| Loudspeaker | `shapeNode` | Haut-parleur | Audiovisual and telephony / Audiovisuel et téléphonie | 36 x 56 | name | none (links stop on the outline) |
| Videoconference system | `shapeNode` | Système de visioconférence | Audiovisual and telephony / Audiovisuel et téléphonie | 64 x 54 | name | none (links stop on the outline) |
| PBX | `shapeNode` | PABX | Audiovisual and telephony / Audiovisuel et téléphonie | 70 x 36 | name | none (links stop on the outline) |
| Desk phone | `shapeNode` | Téléphone fixe | Audiovisual and telephony / Audiovisuel et téléphonie | 54 x 40 | name | none (links stop on the outline) |
| Conference phone | `shapeNode` | Téléphone de conférence | Audiovisual and telephony / Audiovisuel et téléphonie | 60 x 32 | name | none (links stop on the outline) |
| DECT base station | `shapeNode` | Borne DECT | Audiovisual and telephony / Audiovisuel et téléphonie | 40 x 50 | name | none (links stop on the outline) |
| Headset | `shapeNode` | Casque téléphonique | Audiovisual and telephony / Audiovisuel et téléphonie | 46 x 44 | name | none (links stop on the outline) |
| VoIP gateway | `shapeNode` | Passerelle VoIP | Audiovisual and telephony / Audiovisuel et téléphonie | 60 x 40 | name | none (links stop on the outline) |
| Telephone network | `shapeNode` | Réseau téléphonique | Audiovisual and telephony / Audiovisuel et téléphonie | 60 x 40 | name | none (links stop on the outline) |
| Cloud | `shapeNode` | Nuage | Cloud / Cloud | 100 x 60 | name | none (links stop on the outline) |
| Region | `shapeNode` | Région | Cloud / Cloud | 360 x 240 | name | none (links stop on the outline) |
| Instance | `shapeNode` | Instance | Cloud / Cloud | 50 x 50 | name | none (links stop on the outline) |
| Object storage | `shapeNode` | Stockage objet | Cloud / Cloud | 46 x 46 | name | none (links stop on the outline) |
| Managed database | `shapeNode` | Base de données managée | Cloud / Cloud | 46 x 50 | name | none (links stop on the outline) |
| CDN | `shapeNode` | CDN | Cloud / Cloud | 50 x 40 | name | none (links stop on the outline) |
| DNS | `shapeNode` | DNS | Cloud / Cloud | 50 x 40 | name | none (links stop on the outline) |
| Monitoring | `shapeNode` | Supervision | Cloud / Cloud | 56 x 46 | name | none (links stop on the outline) |
| Application | `shapeNode` | Application | Applications / Applications | 56 x 44 | name | none (links stop on the outline) |
| Web application | `shapeNode` | Application web | Applications / Applications | 56 x 44 | name | none (links stop on the outline) |
| Mobile application | `shapeNode` | Application mobile | Applications / Applications | 30 x 50 | name | none (links stop on the outline) |
| Service | `shapeNode` | Service | Applications / Applications | 50 x 44 | name | none (links stop on the outline) |
| Container | `shapeNode` | Conteneur | Applications / Applications | 60 x 36 | name | none (links stop on the outline) |
| Container cluster | `shapeNode` | Cluster de conteneurs | Applications / Applications | 64 x 50 | name | none (links stop on the outline) |
| Function | `shapeNode` | Fonction | Applications / Applications | 46 x 46 | name | none (links stop on the outline) |
| Database | `shapeNode` | Base de données | Applications / Applications | 40 x 50 | name | none (links stop on the outline) |
| Message queue | `shapeNode` | File de messages | Applications / Applications | 64 x 36 | name | none (links stop on the outline) |
| API gateway | `shapeNode` | Passerelle API | Applications / Applications | 56 x 40 | name | none (links stop on the outline) |
| Cache | `shapeNode` | Cache | Applications / Applications | 46 x 50 | name | none (links stop on the outline) |
| Identity | `shapeNode` | Identité | Applications / Applications | 50 x 44 | name | none (links stop on the outline) |
| Scheduled task | `shapeNode` | Tâche planifiée | Applications / Applications | 46 x 46 | name | none (links stop on the outline) |
| File | `shapeNode` | Fichier | Applications / Applications | 36 x 46 | name | none (links stop on the outline) |

Rack and rack equipment carry extra fields (the build copies them from the tool):

- Rack: `<rackNode>` with `<units>42</units>`
- Server 1U: `<rackEquipmentNode>` with `<kind name="SERVER" /> <units>1</units> <ports>4</ports> <uplinks>0</uplinks> <portType name="COPPER" />`
- Server 2U: `<rackEquipmentNode>` with `<kind name="SERVER" /> <units>2</units> <ports>4</ports> <uplinks>0</uplinks> <portType name="COPPER" />`
- Server 4U: `<rackEquipmentNode>` with `<kind name="SERVER" /> <units>4</units> <ports>8</ports> <uplinks>0</uplinks> <portType name="COPPER" />`
- Switch: `<rackEquipmentNode>` with `<kind name="SWITCH" /> <units>1</units> <ports>48</ports> <uplinks>4</uplinks> <portType name="COPPER" />`
- Router: `<rackEquipmentNode>` with `<kind name="ROUTER" /> <units>1</units> <ports>8</ports> <uplinks>0</uplinks> <portType name="COPPER" />`
- Firewall: `<rackEquipmentNode>` with `<kind name="FIREWALL" /> <units>1</units> <ports>8</ports> <uplinks>0</uplinks> <portType name="COPPER" />`
- Storage array: `<rackEquipmentNode>` with `<kind name="STORAGE" /> <units>2</units> <ports>4</ports> <uplinks>0</uplinks> <portType name="COPPER" />`
- Copper patch panel: `<rackEquipmentNode>` with `<kind name="PATCH_PANEL" /> <units>1</units> <ports>24</ports> <uplinks>0</uplinks> <portType name="COPPER" />`
- Fiber patch panel: `<rackEquipmentNode>` with `<kind name="PATCH_PANEL" /> <units>1</units> <ports>12</ports> <uplinks>0</uplinks> <portType name="FIBER" />`
- PDU: `<rackEquipmentNode>` with `<kind name="PDU" /> <units>1</units> <ports>8</ports> <uplinks>0</uplinks> <portType name="COPPER" /> <orientation name="HORIZONTAL" />`
- Vertical PDU: `<rackEquipmentNode>` with `<kind name="PDU" /> <units>1</units> <ports>12</ports> <uplinks>0</uplinks> <portType name="COPPER" /> <orientation name="VERTICAL" />`
- UPS: `<rackEquipmentNode>` with `<kind name="UPS" /> <units>2</units> <ports>8</ports> <uplinks>0</uplinks> <portType name="COPPER" />`
- KVM console: `<rackEquipmentNode>` with `<kind name="KVM_CONSOLE" /> <units>1</units> <ports>0</ports> <uplinks>0</uplinks> <portType name="COPPER" />`
- KVM switch: `<rackEquipmentNode>` with `<kind name="KVM_SWITCH" /> <units>1</units> <ports>8</ports> <uplinks>0</uplinks> <portType name="COPPER" />`
- Cable manager: `<rackEquipmentNode>` with `<kind name="CABLE_MANAGER" /> <units>1</units> <ports>0</ports> <uplinks>0</uplinks> <portType name="COPPER" />`
- Shelf: `<rackEquipmentNode>` with `<kind name="SHELF" /> <units>1</units> <ports>0</ports> <uplinks>0</uplinks> <portType name="COPPER" />`
- Blank panel: `<rackEquipmentNode>` with `<kind name="BLANK" /> <units>1</units> <ports>0</ports> <uplinks>0</uplinks> <portType name="COPPER" />`

### Common elements available here

`noteNode`, `imageNode`, `containerNode`, `freeTextNode`, `markerNode`, `lineNode`, `basicRectangleNode`, `basicPolygonNode`, `basicEllipseNode`, `basicArrowNode` (see references/common.md)

### Links

| # | XML tag | Tool (EN / FR) | Drawn as (start head / end head / line / path) | Properties that make this variant |
|---|---|---|---|---|
| 0 | `genericEdge` | Line / Trait | NONE / NONE / SOLID / AUTO | `<lineStyle name="SOLID" /> <angleStyle name="RAW" /> <startArrowHead name="NONE" /> <endArrowHead name="NONE" /> <bentStyle name="AUTO" />` |
| 1 | `genericEdge` | Arrow / Flèche | NONE / BLACK_TRIANGLE / SOLID / AUTO | `<lineStyle name="SOLID" /> <angleStyle name="RAW" /> <startArrowHead name="NONE" /> <endArrowHead name="BLACK_TRIANGLE" /> <bentStyle name="AUTO" />` |
| 2 | `genericEdge` | Double arrow / Double flèche | BLACK_TRIANGLE / BLACK_TRIANGLE / SOLID / AUTO | `<lineStyle name="SOLID" /> <angleStyle name="RAW" /> <startArrowHead name="BLACK_TRIANGLE" /> <endArrowHead name="BLACK_TRIANGLE" /> <bentStyle name="AUTO" />` |
| 3 | `genericEdge` | Dotted line / Pointillés | NONE / NONE / DOTTED / AUTO | `<lineStyle name="DOTTED" /> <angleStyle name="RAW" /> <startArrowHead name="NONE" /> <endArrowHead name="NONE" /> <bentStyle name="AUTO" />` |
| 4 | `genericEdge` | Curved arrow / Flèche courbée | NONE / BLACK_TRIANGLE / SOLID / AUTO | `<lineStyle name="SOLID" /> <angleStyle name="ROUNDED2" /> <startArrowHead name="NONE" /> <endArrowHead name="BLACK_TRIANGLE" /> <bentStyle name="AUTO" />` |

Text properties of the links and their default block style:

- `genericEdge`: `endLabel` = `text-align:center;font-size:12pt;`, `middleLabel` = `text-align:center;font-size:12pt;`, `startLabel` = `text-align:center;font-size:12pt;`

### Connection rules (which link may go from which element to which)

The generic links (`genericEdge`: Line, Arrow, Double arrow, Dotted line, Curved arrow) join any two elements but markers and free lines, including an element to itself. Grouping areas (`containerNode`) and free texts accept no other link. The diagram's own links follow these rules (start element -> end element : links):

- (only the generic links)

### Containment (elements written inside `<children>` of another, location relative to it)

- none: every element goes directly in `<nodes>`

<!-- END GENERATED -->
