package com.headunit.launcher

import android.content.Context
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import org.json.JSONObject

/** Stable SharedPreferences names. Keep these values unchanged to preserve existing user settings. */
internal object PreferenceKeys {
    const val API_KEY = "apikey"
    const val MAP_STYLE = "mapstyle"
    const val MAP_DETAIL = "mapdetail"
    const val MAP_LITE = "maplite"
    const val GOOGLE_API_KEY = "gkey"
    const val MAPBOX_PROMPT = "mbprompt"
    const val MAPBOX_PROMPTED = "mbprompted"
    const val MAPBOX_MIGRATED = "mbmigrated"
    const val LOCATOR = "locator"
    const val LOCATOR_IMAGE = "locimg"
    const val LOCATOR_IMAGE_TURNS = "locimgturn"
    const val LOCATOR_IMAGE_CIRCLE = "locimgcircle"
    const val LOCATOR_IMAGE_CLEAR = "locimgclear"
    const val MODEL_SHAPE = "modelshape"
    const val MODEL_GLOW = "modelglow"
    /** Your own 3D model: "<stamp>|<bytes>|<longest side>|<file name>" (the file itself is in the app's storage). */
    const val OWN_MODEL = "ownmodel"
    /** How far your own 3D model is turned, in degrees, so it points the way you drive. */
    const val MODEL_TURN = "modelturn"
    const val CAR_COLOUR = "carcolour"
    const val ARROW_COLOUR = "arrowcolour"
    const val TRAFFIC = "traffic"
    const val SATELLITE = "satellite"
    const val BUILDINGS_3D = "buildings3d"
    const val SIGNALS = "signals"
    const val HAZARD_ICONS = "hazardicons"
    const val LAMPS = "lamps"
    const val TREES = "trees"
    const val PATHS = "paths"
    const val RAIN_RADAR = "radar"
    const val RAIN_EFFECTS = "rainfx"
    /** Settings > Weather: which kinds of weather are shown on the map (with live weather on). */
    const val WX_RAIN = "wxrain"
    const val WX_SNOW = "wxsnow"
    const val WX_FOG = "wxfog"
    const val MAP_FPS = "mapfps"
    const val UI_SCALE = "uiscale"
    const val UI_AUTO_SCALE = "uiauto"
    /** One-time migration marker for the 85%-based UI scale baseline. */
    const val UI_SCALE_BASELINE_V2 = "uiscalebaselinev2"
    const val SOUND_MODE = "soundmode"
    /** Spoken turns on a walk or ride (on by default). */
    const val WALK_VOICE = "walkvoice"
    const val FUEL_TYPE = "fueltype"
    /** The car picked in Settings, Fuel: "a6", "e87", "custom" or "own". */
    const val FUEL_CAR = "fuelcar"
    const val PACK_REGION = "packregion"
    const val ETA_NUMBER = "etanum"
    const val ETA_NAME = "etaname"
    const val LANE_STYLE = "lanestyle"
    const val LANE_STRIP = "lanestrip"
    const val THEN_MODE = "thenmode"
    const val THEN_STYLE = "thenstyle"
    const val MAIN_CARD_SIZE = "maincardsize"
    const val MAIN_TEXT_SIZE = "maintextsize"
    const val MAIN_SPEED_SIZE = "mainspeedsize"
    const val MAIN_BUTTON_SIZE = "mainbuttonsize"
    const val MAIN_ARROW_SIZE = "mainarrowsize"
    const val CAR_CARD_SIZE = "carcardsize"
    /** The turn card's arrow, height and width (%), on the phone / head unit and on Android Auto (ZarulOfficial #317). */
    const val TURN_ARROW = "turnarrow"
    const val TURN_HEIGHT = "turnheight"
    /** The full turn card (distance and exit on top, road under it) however far off the turn is, not one slim line beyond about 2 km (desko1973 #574). */
    const val TURN_FULL_FAR = "turnfullfar"
    const val TURN_WIDTH = "turnwidth"
    const val CAR_TURN_ARROW = "carturnarrow"
    const val CAR_TURN_HEIGHT = "carturnheight"
    const val CAR_TURN_WIDTH = "carturnwidth"
    /** The Overall size (percent) the car's turn card was sized at with its own sliders, which it then keeps; 0 = follows Overall size. */
    const val CAR_TURN_AT_SCALE = "carturnatscale"
    const val CAR_TEXT_SIZE = "cartextsize"
    const val CAR_SPEED_SIZE = "carspeedsize"
    /** The speed limit sign on the car screen, as a percentage of its usual size (pc4096: it looked too small beside the speedometer). */
    const val CAR_LIMIT_SIZE = "carlimitsize"
    const val CAR_BUTTON_SIZE = "carbuttonsize"
    const val CAR_ARROW_SIZE = "cararrowsize"
    const val MAP_THEME = "maptheme"
    const val MAP_COLOURS = "mapcolours"
    /** The map's lettering: "" = Mapbox's own (DIN Pro), or one of Mapbox's fonts (karthikeyansr: easier to read). */
    const val MAP_FONT = "mapfont"
    const val TRIP_HUD = "triphud"
    const val TRIP_OPEN = "tripopen"
    const val TRIP_PANEL = "trippanel"
    // the bar along the bottom while navigating (upright screen): "compact" (default) or "original"
    const val TRIP_BAR = "tripbar"
    const val TRIP_PAGE = "trippage"
    // the map buttons while navigating (upright screen): "dock" (default), "tiles" or "stock"
    const val MAP_KEYS = "mapkeys"
    /** The Google Play testers invitation (GitHub edition): "never", or when to show it next (milliseconds); "" = not shown yet. */
    const val PLAY_INVITE = "playinvite"
    /** Your own places in the row next to Home and Work (the starred ones). */
    const val ROW_PLACES = "rowplaces"
    const val MAP_RESOLUTION = "mapres"
    const val MAPBOX_TOKEN = "mbtoken"
    /** Met Office Weather DataHub key (Site-Specific): current weather from the Met Office instead of Open-Meteo. */
    const val METOFFICE_KEY = "metofficekey"
    const val MAPBOX_AUTO_NETWORK = "mbautonet"
    const val MAPBOX_LOGO = "mblogo"
    const val ARROW_PERCENT = "arrowpct"
    /** The arrow's size when it hasn't been changed, in percent: 180 (it was 240, which looked too big on a fresh install, on head
     *  units and phones, and on Android Auto, whose arrow is worked out from it). */
    const val ARROW_PERCENT_DEFAULT = 180
    const val SPEED_SIZE = "speedsize"
    const val THEME = "theme"
    const val NIGHT_FROM = "nightfrom"
    const val DAY_FROM = "dayfrom"
    const val SETUP_DONE = "setupdone"
    const val OFF_MAP = "offmap"
    const val OFFLINE_MODE = "offlinemode"
    const val SHORTCUTS = "shortcuts"
    const val LIVE_ALTERNATIVES = "livealts"
    const val ALT_ROUTE_COLOUR = "altroutecolour"
    const val ROUTE_COLOUR = "routecolour"
    const val FASTER_ROUTE = "fasterroute"
    const val CAMERA_WARNINGS = "cameras"
    /** How speed cameras are warned about (#436): "both" (chime and voice), "voice", "chime" or "silent" (the screen only). */
    const val CAM_HOW = "camhow"
    /** The same for average speed checks, roadworks and hazards, and jams: "both", "voice", "chime" or "silent". */
    const val AVG_HOW = "avghow"
    const val WORKS_HOW = "workshow"
    const val JAM_HOW = "jamhow"
    /** The camera banner on screen as you come up to one (#436). */
    const val CAM_POPUP = "campopup"
    /** Upright screen: the trip sheet is slim; these keep a part of it showing all the time (all off to start with). */
    const val SHEET_BAR_FULL = "sheetbarfull"
    const val SHEET_NEXT_STOP = "sheetnextstop"
    const val SHEET_CHIPS = "sheetchips"
    const val SHEET_FUEL = "sheetfuel"
    /** Upright screen, home sheet: every notice shows when it's folded (off: the two most important, and how many more). */
    const val SHEET_ALL_NOTICES = "sheetallnotices"
    /** Upright screen, not on a route: the search bar at the bottom, within reach, instead of at the top (off to start with). */
    const val SEARCH_BOTTOM = "searchbottom"
    /** The car screen as last reported ("1801x809@240") and whether its dpi looks wrong for its size ("small", "large" or ""), written by the
     *  car's session and read by the phone, which asks once whether the text there is the right size. */
    const val CAR_SCREEN_KEY = "carscreenkey"
    const val CAR_DPI_DOUBT = "cardpidoubt"
    /** The car screen (its key) the question was last answered for. */
    const val CAR_DPI_ANSWERED = "cardpianswered"
    /** The map buttons at the bottom right, above or beside the speed, where a thumb reaches, instead of at the side or top (off to start with). */
    const val RAIL_REACH = "railreach"
    /** Say a new speed limit when it goes up too (off: only when it goes down). */
    const val LIMIT_UP_TOO = "limituptoo"
    /** Pop-ups for every warning (schools, bumps, weather…); off (the default) only cameras, sharp bends and traffic jams pop up. */
    const val ALL_POPUPS = "allpopups"
    /** The services list along the route: motorway services only, without rest and picnic areas (#437). */
    const val SERVICES_MW_ONLY = "svcmwonly"
    const val VOICE = "voice"
    const val TRIPS = "trips"
    const val PLACES_CUSTOM = "places_custom"
    /** The stops page: the people you visit, and which of the two lists is open ("places", "contacts" or "" for folded away). */
    const val PLACES_CONTACTS = "places_contacts"
    const val STOPS_TAB = "stopstab"
    /** Settings > HUD: how the places found by Fuel, Parking, Toilets... look, in the list and on the map: "1" (default) to "5", or "stock". */
    const val FIND_LOOK = "findlook"
    /** The route choice on an upright phone (ui/RouteSheet.kt): "1", "3", "5", "6", or "stock" for the original panel. */
    const val ROUTE_LOOK = "routelook"
    /** The trip card's page of what's ahead (ui/EventsPage.kt): "a", "b" (default) or "c". */
    const val EVENTS_LOOK = "eventslook"
    /** The search page on an upright screen (ui/SearchPage.kt): "1", "2" (default), "5", "6", or "stock" for the list over the map. */
    const val SEARCH_LOOK = "searchlook"
    const val PLACES_FAVOURITES = "places_fav"
    /** Settings > On the map: your favourites as stars on the map (#249). */
    const val FAVS_ON_MAP = "favsonmap"
    /** Size of the saved places on the map (Home, Work, favourites, starred places), in percent. */
    const val SAVED_ICON_SIZE = "savediconsize"
    const val PLACES_ROUTES = "places_routes"
    const val CAR_TRIP_BTNS = "car_trip_btns"
    /** Set once the Add stop button has been added to a trip card whose buttons were already picked by hand. */
    const val CAR_TRIP_STOP_ADDED = "car_trip_stop_added"
    const val CAR_TRIP_BTN_SIZE = "car_trip_btn_size"
    /** Android Auto split screen: the trip card as a "bar" along the bottom or a "column" on the left (GitHub). */
    const val CAR_SPLIT_TRIP = "car_split_trip"
    const val PLACES_RECENT = "places_recent"
    const val PLACES_SEEN = "places_seen"
    const val PLACE_PARKED = "place_parked"
    const val DRIVE = "drive"
    const val DISTANCE_UNIT = "distunit"
    const val TEMPERATURE_UNIT = "tempunit"
    const val TRAFFIC_WARNING = "warntol"
    /** The limit sign flashes when you're over by more than these (desko1973 #323): on, the margins in towns (limits up to
     *  60 km/h or 40 mph) and outside, and whether they're km/h / mph or % of the limit. */
    const val FLASH_OVER = "flashover"
    /** The speed limit's beeps and voice (over the limit, and when it changes) on or off on their own, the other alerts kept (testers). */
    const val LIMIT_SOUNDS = "limitsounds"
    /** Says "Slow down" after the beep for going over the limit (Dotancom #345). */
    const val SAY_SLOW_DOWN = "sayslowdown"
    /** Says "Slow down" when the driver's chosen top speed is reached (#345). */
    const val SAY_TOP_SPEED = "saytopspeed"
    /** The sound of the over-the-limit and top-speed alerts: "double" (the usual beep), "siren" or "buzz" (ILDEMONICO, #335). */
    const val SPEED_ALERT_SOUND = "speedalertsound"
    /** Keeps the speed alert going with the app in the background, with or without a route (ILDEMONICO, #335). */
    const val BG_SPEED_ALERT = "bgspeedalert"
    /** A top speed of your own (km/h, or mph in miles): a beep and "Slow down" when you reach it, whatever the limit. "0" is off (Dotancom #345). */
    const val ALERT_TOP_SPEED = "topspeed"
    /** The pop-up banner when the limit changes (karthikeyansr #328): off leaves the sign itself (it pulses) and the one on the route. */
    const val LIMIT_POPUP = "limitpopup"
    const val FLASH_TOWN = "flashtown"
    const val FLASH_OUT = "flashout"
    const val FLASH_PCT = "flashpct"
    const val RIBBON = "ribbon"
    const val JUNCTION_VIEW = "junctionview"
    /** How close the lane view and junction close-up come in: "-1" further, "0" usual, "1" closer, "2" closest (#415). */
    const val JUNCTION_ZOOM = "junctionzoom"
    /** Keeps the map close behind you, lane markings showing, the whole way on a route, not just near junctions (karthikeyansr-lgtm #573). Off by default. */
    const val CLOSE_VIEW = "closeview"
    const val PERFORMANCE_METER = "perfmeter"
    const val UPDATE_LAST_CHECK = "updlast"
    const val WHATS_NEW_SEEN_VERSION = "whatsnew_seen_version"
    /** The notes the What's new card last showed, so Settings › Version › What's new can bring them back (GitHub #149). */
    const val WHATS_NEW_LAST_NOTES = "whatsnew_last_notes"
    /** Every change the What's new card has already shown on this unit (one tidied line each), so it never shows one twice. */
    const val WHATS_NEW_SHOWN = "whatsnew_shown"
    const val AUTO_START_ROUTE = "autostartroute"
    const val AUTO_START_SECONDS = "autostartseconds"
    // Additional legacy keys centralised without changing their persisted names.
    const val AMBMAP = "ambmap"
    const val AMBREACT = "ambreact"
    const val ARRIVALFX = "arrivalfx"
    const val AVGZONES = "avgzones"
    const val AVOID_FERRY = "avoid_ferry"
    /** Keep off car trains (the Channel Tunnel shuttle, the Swiss and Austrian Alpine ones): Resul9704, #176 */
    const val AVOID_TRAIN = "avoid_train"
    /** A clock with the speedometer, for head units whose status bar is covered (bijindas) */
    const val CLOCK_MAP = "clockmap"
    /** Automatic backup (bijindas): the folder it goes to ("" = off), one file or a week of them, and when it last ran */
    const val AUTO_BACKUP_DIR = "autobackupdir"
    const val AUTO_BACKUP_KEEP = "autobackupkeep"
    const val AUTO_BACKUP_AT = "autobackupat"
    const val AVOID_MOTORWAY = "avoid_motorway"
    /** Avoid motorways only on short trips (with [AVOID_MOTORWAY] off), and how short, in metres in a straight line (#413). */
    const val AVOID_MOTORWAY_SHORT = "avoid_motorway_short"
    const val AVOID_MOTORWAY_UNDER = "avoid_motorway_under"
    const val AVOID_TOLL = "avoid_toll"
    const val AVOID_UNPAVED = "avoid_unpaved"
    /** Soft preference for higher-class roads in offline Valhalla car routes only. */
    const val PREFER_MAIN_ROADS = "prefer_main_roads"
    const val AVOIDZONES = "avoidzones"
    const val BREAKREMIND = "breakremind"
    const val BRIGHT = "bright"
    const val BUMPS = "bumps"
    const val CAMBANOBEY = "cambanobey"
    /** Countries whose "camera alerts are off here" message has already been shown (comma-separated codes): it's said once, ever. */
    const val CAMBAN_SEEN = "cambanseen"
    const val CARSCALE = "carscale"
    const val CARTHEME = "cartheme"
    const val CINEMATIC = "cinematic"
    const val CLEARVIEW = "clearview"
    const val COUNTRY = "country"
    const val COUNTRYDETECTED = "countrydetected"
    const val CRUISE = "cruise"
    /** "Heading E" after the road name in that pill (liamstears: a switch of its own). */
    const val CRUISE_HEADING = "cruise_heading"
    /** Where the road name goes while driving: "arrow" (under your arrow), "bottom" (a steady pill at the bottom) or "off" (#582). */
    const val ROAD_NAME_AT = "roadnameat"
    /** Petrol stations, chargers and car parks as their own icons on the map, which stay on while driving (#577). */
    const val POI_FUEL = "poifuel"
    const val POI_EV = "poiev"
    const val POI_PARK = "poipark"
    /** A portrait screen with no route: just the search bar at the top, and your places, music and notices in a sheet along the bottom. */
    const val PORTRAIT_SHEET = "portraitsheet"
    const val DATAPROV = "dataprov"
    const val DATASNOOZE = "datasnooze"
    const val DEMO = "demo"
    const val DIMNIGHT = "dimnight"
    /** Dim the screen while the route goes through a tunnel, day or night (desko1973 #471). */
    const val DIMTUNNEL = "dimtunnel"
    const val DRIVELOCK = "drivelock"
    /** The media bar on the driving screen (Reddit, mrEnmi). */
    const val MEDIA_BAR = "media_bar"
    /** Settings > HUD > Music player: "off", or the design "1", "2", "4", "5" (default), "5b", "6". */
    const val MUSIC_HUD = "musichud"
    /** Whether the music player is left open. */
    const val MUSIC_OPEN = "musicopen"
    const val MUSIC_Y = "musicy"
    /** Settings > HUD > Turn card design: "stock", "a" (default), "b", "d". */
    const val LANE_WHEN = "lanewhen"
    /** Lanes: "all", "main", "turns" or "own"; and for each kind of road (LaneRules.Road.key) what's shown, from how many lanes, and from how far. */
    const val LANE_LEVEL = "lanelevel"
    const val LANE_KINDS = "lanekinds_"
    const val LANE_LEAST = "laneleast_"
    const val LANE_FROM = "lanefrom_"
    /** The settings list's signs: "strong" (filled) or "soft". */
    const val MENU_LOOK = "menulook"
    /** The traffic on the roads in the colours for time gained and lost. */
    const val TRAFFIC_OWN = "trafficown"
    /** Lanes also at junctions passed straight on. */
    const val LANES_STRAIGHT = "lanesstraight"
    /** The warning card under the turn card: "dock" (joined to it) or "ring" (apart); its line when docked: "glow" or "fine". */
    const val WARN_CARD = "warncard"
    const val WARN_EDGE = "warnedge"
    /** The weather circle on the map while navigating: on or off, where ("speed": over the speedometer, "other": on the other side), how far
     *  up from there (0 to 1000), its size (%, 100: like the speedometer), and the page last swiped to. */
    const val WX_HUD = "wxhud"
    const val WX_HUD_SIDE = "wxhudat"
    const val WX_HUD_Y = "wxhudup"
    const val WX_HUD_SIZE = "wxhudsize"
    const val WX_HUD_PAGE = "wxhudpage"
    /** The colours for time gained and lost (GainColours.kt), and the two picked by hand (hue, saturation, brightness). */
    const val GAIN_PAIR = "gainpair"
    const val GAIN_OWN = "gainown"
    const val LOSS_OWN = "lossown"
    /** Which way a swipe on each round display goes: "v" up and down, "h" left and right. */
    const val SWIPE_SPEED = "swipespeed"
    const val SWIPE_TRIP = "swipetrip"
    const val SWIPE_WX = "swipewx"
    const val SWIPE_BEND = "swipebend"
    /** The curve display: "next", "road" or "off". */
    const val BEND_HUD = "bendhud"
    /** Where the round displays are, from the bottom up: "speed,wx|trip" (left|right); empty: worked out from the other settings. */
    const val HUD_SPOTS = "hudspots"
    /** Live sharing (LiveShare.kt): the GitHub key, the share under way and what's still to be deleted; what's shown and how often; and where its button is ("over" or "beside"). */
    const val LIVE_KEY = "livekey"
    /** Something has come from Waze once, so its guide is done. */
    const val WAZE_HEARD = "wazeheard"
    /** The card on the start page that says what is still to be set up; false once put away. */
    const val SETUP_NUDGE = "setupnudge"
    const val LIVE_NOW = "livenow"
    const val LIVE_GONE = "livegone"
    const val LIVE_SPEED = "livespeed"
    const val LIVE_ROUTE = "liveroute"
    const val LIVE_EVERY = "liveevery"
    const val LIVE_BUTTON = "livebutton"
    const val MUSIC_SIDE = "musicside"
    /** The map menu as one pill: which side it's on, and how far down (thousandths of the way). */
    const val KEYS_SIDE = "keysside"
    const val KEYS_PLACE = "keysplace"
    /** The map pill opened: "grid" or "list"; where Mapbox's logo stands: "pill", "bottom", "top" or "off" (ui/MapPillar.kt). */
    const val KEYS_MENU = "keysmenu"
    const val LOGO_PLACE = "logoplace"
    /** How fast each part moves, in percent (ui/Pace.kt). */
    const val PACE_CARD = "pacecard"
    const val PACE_TURN = "paceturn"
    const val PACE_HUD = "pacehud"
    const val PACE_START = "pacestart"
    const val PACE_MENU = "pacemenu"
    const val KEYS_PLACE_HOME = "keysplacehome"
    /** The upright start page: "a1", "a2", "a3" (ui/StartPage.kt) or "stock", and what its list shows: "places" or "routes". */
    const val START_LOOK = "startlook"
    const val START_LIST = "startlist"
    /** The weather's card under the turn card: whether it looks like the cameras' ("" yes, "own" not), and its own form and line. */
    const val CARD_SAME = "cardsame"
    const val WX_CARD = "wxcard"
    const val WX_EDGE = "wxedge"
    /** The pins on the map: "shape" (each kind its own shape) or "capsule" (round, standing on its name). */
    const val MAP_PINS = "mappins"
    const val TURN_DESIGN = "turndesign"
    const val WAZE_ALERTS = "wazealerts"
    const val WAZE_CAM = "wazecam"
    const val WAZE_WORKS = "wazeworks"
    const val WAZE_HAZARD = "wazehazard"
    const val WAZE_JAM = "wazejam"
    /** The Clean view button on the map: 0 full view, 2 map only. Value 1 is the retired Minimal view (#358). */
    const val CLEAN_VIEW = "cleanview"
    /** Map buttons switched off in Settings > Map buttons, comma separated (compass, report, sound, routes, clean, overview). Overview starts off. */
    const val RAIL_HIDDEN = "rail_hidden"
    const val DRIVESIMPLE = "drivesimple"
    const val EVMPK = "evmpk"
    const val EVPPK = "evppk"
    const val FACADES = "facades"
    const val FFID = "ffid"
    const val FFSECRET = "ffsecret"
    const val FLYOVER = "flyover"
    const val FORCESETUP = "forcesetup"
    const val FUELMPG = "fuelmpg"
    const val FUELPPL = "fuelppl"
    /** The fuel (or charging) the trip has really cost so far, on the trip card, and its total when you arrive (ZarulOfficial #316). */
    const val LIVE_FUEL = "livefuel"
    const val FURNITURE3D = "furniture3d"
    const val GLASS = "glass"
    /** Settings › Screen › App theme: "classic" (flat cards) or "horizon" (after Mapbox's navigation demo: flat panels, rounded-square buttons). */
    const val APP_STYLE = "appstyle"
    /** The colours of the whole app (ThemePreset.kt): "blue" (default), "purple"..., "dark_blue"..., or "own:..." for one made with the sliders. */
    const val APP_PRESET = "apppreset"
    const val PRESETS_OWN = "presetsown"
    /** Picking the app's colours puts the map's night in the same ones. */
    const val MAP_FOLLOWS = "mapfollows"
    /** At a corner on the route the map and arrow stay with the road you're on until you turn (CornerView). */
    const val CORNER_WAIT = "cornerwait"
    /** Scenic country roads: the nicest route to drive goes first, up to so many half minutes longer than the quickest. */
    const val FUN_ROUTES = "fun_routes"
    const val FUN_EXTRA = "fun_extra"
    const val FUN_TOWNS = "fun_towns"
    const val FUN_SMALL = "fun_small"
    const val FUN_LONG = "fun_long"
    const val FUN_POINTS = "fun_points"
    /** Your arrow in this app's own shapes (LOCATOR "m3e"): a, b or c, and how wide the line round it is. */
    const val ARROW_SHAPE = "arrowshape"
    const val ARROW_EDGE = "arrowedge"
    /** The signs of cameras and other warnings (1, 3, 6), whether they say who they come from, and how (pill, coins). */
    const val CAM_LOOK = "camlook"
    const val SHOW_SOURCE = "showsource"
    const val INDEX_LOOK = "indexlook"
    /** The pill with the road you're on: "split" (two shades, like the arrow) or "plain"; its road numbers' colours: "road" (as on the road) or "theme". */
    const val ROAD_PILL = "roadpill"
    const val SIGN_COLS = "signcols"
    /** The map's street names as they're really written (not in capitals), and the towns' names: "stock", "pill" or "dot". */
    const val STREET_CASE = "streetcase"
    const val TOWN_LOOK = "townlook"
    /** How light the roads are on a nearly black map: "0" (as the colours have them) to "3". */
    const val ROAD_LIGHT = "roadlight"
    /** The new arrow was put in place of the one before it once. */
    const val ARROW_MOVED = "arrowmoved"
    /** The number of the newest list of changes seen ([ForkNews]). */
    const val NEWS_SEEN = "forknews"
    /** The original app's own route planning and suggestions: no scenic roads, no stretches to swap. */
    const val CLASSIC_ROUTES = "classic_routes"
    /** Stretches to swap: on, how many minutes longer each may be, how many, only nicer ones, and while driving. */
    const val PIECES = "pieces"
    const val PIECES_MORE = "pieces_more"
    const val PIECES_COUNT = "pieces_count"
    const val PIECES_NICER = "pieces_nicer"
    const val PIECES_DRIVE = "pieces_drive"
    /** The line along both sides of the route: "dark" or "light". */
    const val ROUTE_EDGE = "route_edge"
    /** The fine light line round the cards with the dark app presets. */
    const val CARD_EDGES = "cardedges"
    /** The card along the bottom of the upright screen: "square" (default), "round" (its lower corners like its upper ones) or "off" (no line round it). */
    const val BOTTOM_CARD = "bottomcard"
    const val HABITS = "habits"
    const val HAZARDRADAR = "hazardradar"
    const val INCIDENTS = "incidents"
    const val KEEPON = "keepon"
    /** Phone: keep the screen on with no route too, for watching the traffic on the map (#369). */
    const val KEEPON_NOROUTE = "keepon_noroute"
    const val LAMPGAP = "lampgap"
    const val LANDMARKS3D = "landmarks3d"
    const val LASTLAT = "lastlat"
    const val LASTLON = "lastlon"
    const val LIMITCHANGE = "limitchange"
    /** How a limit change is told: "both" chime then voice, "voice", "chime" (LIMITCHANGE off: not at all). */
    const val LIMITCHANGE_HOW = "limitchange_how"
    const val LIMITEST = "limitest"
    /** Show speed limits at all (Settings › Screen & sizes › Speed display); off hides the sign, the over-the-limit warnings and the signs on the map. */
    const val SHOW_LIMITS = "showlimits"
    /** Where the speed limit sign's figure comes from: "auto" (as before), "mapbox" or "tomtom" (#527, #562). */
    const val LIMIT_SOURCE = "limitsrc"
    const val LIVECARD = "livecard"
    const val MAPFAST = "mapfast"
    const val MAPSPEED = "mapspeed"
    const val MBAUTOROUTE = "mbautoroute"
    const val MBHOMEKM = "mbhomekm"
    const val MBLOOK = "mblook"
    const val MBREGIONS = "mbregions"
    const val NIGHTSKY = "nightsky"
    const val PACKINSTALLED = "packinstalled"
    const val PACKNAG = "packnag"
    const val PARKPROMPT = "parkprompt"
    const val PLACE_HOME = "place_home"
    const val PLANNED = "planned"
    const val POLICEALERTS = "policealerts"
    /** Warnings for the traffic service's "Police directing traffic" incidents (on by default; Settings > Alerts > Hazards). */
    const val POLICE_WARN = "policewarn"
    const val POLICEREP = "policerep"
    const val PREDICT = "predict"
    const val QUICKLIST = "quicklist"
    /** Turn card colour: green (usual), black, grey, navy, purple. */
    const val TURN_CARD_COLOUR = "turncardcolour"
    /** Android Auto: search bar height, 70 to 100 per cent. */
    const val CAR_BAR_HEIGHT = "carbarheight"
    /** Search as you type (on), or only when you press the keyboard's search key (off). */
    const val SEARCH_AS_TYPE = "searchastype"
    /** The largest Overall size (%) the car screen last seen fits without a cramped layout (written by the car, shown in the setting). */
    const val CARSCALE_MAX = "carscale_max"
    /** Android Auto: the search bar, Home / Work and shortcuts drawn on the map (off for rotary-knob cars that can't tap them, #222). */
    const val CAR_MAPUI = "car_mapui"
    /** When one of your saved routes fits the trip (#321): "offer" (listed first, and picked), "start" (start on it straight away) or "off". */
    const val MY_ROUTES = "myroutes"
    /** On a phone, on a route: leaving the app keeps the map going in a small picture-in-picture window (Srikanth1022v #301). */
    const val PIP = "pip"
    /** The traffic colours on the route line and the route bar blend into each other instead of changing in steps (#334). */
    const val BLEND_TRAFFIC = "blendtraffic"
    /** Android Auto's cool running (TheDMAl #327): "off", "auto" (when the phone says it's getting hot) or "always". */
    const val CAR_COOL = "car_cool"
    /** Seconds without a touch before the search bar and places fold away on Android Auto ("0" = never; ZarulOfficial #315). */
    const val CAR_MAPUI_HIDE = "car_mapui_hide"
    /** Android Auto: the sound button (Sound on / Alerts only / Muted) on the map when not navigating. */
    const val CAR_SOUND_BTN = "car_soundbtn"
    /** The map in 3D (true) or flat 2D: remembered between drives, and shared by the phone / head unit and Android Auto. */
    const val VIEW_3D = "view3d"
    /** The donate card has been shown (it's shown once, a day or more after install). */
    const val DONATE_SHOWN = "donateshown"
    /** Your own normal zoom when not on a route, in zoom levels from the standard one (-2 to +2; 0 = standard). */
    const val DEFAULT_ZOOM = "defzoom"
    const val NAV_ZOOM = "navzoom"
    const val ANIMATIONS = "m3eanim"
    const val MAP_KEYS_Y = "mapkeysy"
    /** Off: the zoom stays put instead of following your speed and the junctions (GitHub #154). */
    const val AUTO_ZOOM = "autozoom"
    /** On: on a route, re-centre keeps the zoom you chose (pinch, + or -) instead of going back to automatic (GitHub #623). Off by default. */
    const val KEEP_ZOOM = "keepzoom"
    /** With no route, a round search button in the corner instead of the search bar and its buttons (GitHub #154). */
    const val SEARCH_BUTTON = "search_button"
    /** Clock times: "auto" (the device's own 12 / 24-hour setting), "12" or "24". */
    const val CLOCK = "clock"
    /** The + / - zoom last used when not on a route, kept for next time: on the phone / head unit, and on Android Auto. */
    const val FREE_ZOOM = "freezoom"
    const val FREE_ZOOM_CAR = "freezoomcar"
    /** North up (instead of the way you're heading) chosen last time: on the phone / head unit, and on Android Auto. */
    const val NORTH_UP = "northup"
    /** Number-plate (ALPR) cameras such as Flock's shown on the map (Settings > Map). */
    const val ALPR_CAMS = "alprcams"
    /** The map on the driver's display (Android Auto's instrument cluster), on cars that offer it. */
    const val CLUSTER_MAP = "clustermap"
    /** Card positions: the turn card's side ("auto" follows the steering wheel side, "left", "right"). */
    const val CARDS_SIDE = "cardsside"
    /** Card positions: the trip card ("auto" under the turn card, "left", "centre", "right"). */
    const val TRIP_POS = "trippos"
    /** Card positions: the speedometer's side ("auto" away from the cards, "left", "right"). */
    const val SPEED_SIDE = "speedside"
    /** Card positions on the Android Auto screen: the trip card and the speedometer. */
    const val CAR_TRIP_POS = "cartrippos"
    const val CAR_SPEED_SIDE = "carspeedside"
    /** Mapbox's HD roads: "auto" (on in the UK only), "on" or "off". */
    const val HD_ROADS = "hdroads"
    /** Whether the technical HD lane matching toast is shown during Demo mode (off by default). */
    const val HD_LANE_DIAGNOSTICS = "hdlanediag"
    /** Sharp bends: the yellow chevron stretch on the route and the warning before each. */
    const val BEND_WARN = "bendwarn"
    /** The headlight beam ahead of the arrow at night. */
    const val BEAM = "beam"
    /** On arrival: the building lit, its entrance marked and the walk from the car park. */
    const val ARRIVAL_PLACE = "arrivalplace"
    /** Chimes (speeding, limit change, cameras) as a percentage of full strength, on the voice's channel. */
    const val CHIME_VOL = "chimevol"
    /** On a wide screen, the arrow stays to the side when the cards fold away (instead of moving back to the middle). */
    const val ARROW_SIDE = "arrowside"
    /** The head unit's headlight setting (car_mode) reads the other way round on this unit. */
    const val LAMPS_INVERT = "lampsinvert"
    /** How close the map on the driver's display is: -2 (furthest out) to 1 (closest), 0 normal. */
    const val CLUSTER_ZOOM = "clusterzoom"
    /** Android Auto: use the car's own GPS (position and direction) when it gives one; off uses only the phone's (on by default). */
    const val CAR_GPS = "cargps"
    /** The writing on the driver's display (the turn, time left, distance and arrival): -1 smaller, 0 normal (bigger than it was), 1 larger, 2 largest. */
    const val CLUSTER_TEXT = "clustertext"
    /** Where the turn card sits on the driver's display: 0 (top, as it always was) to 100 (bottom) percent of the part the car shows. */
    const val CLUSTER_CARD_POS = "clustercardpos"
    /** The driver's display shows the main car screen's map and colours, kept flat (on by default); off: Mapbox's plain driving map. */
    const val CLUSTER_SAME_LOOK = "clustersamelook"
    /** The speed camera badge's size on the map, in percent (50 to 350, 100 as it always was). */
    const val CAM_SIZE = "camsize"
    /** Roadworks, closures and hazard signs on the map (50 to 300%; Strong_Force1302, Reddit). */
    const val HAZ_SIZE = "hazsize"
    /** The speed limit signs drawn on the route (50 to 250%, of a size half as big again as they used to be). */
    const val ROUTE_LIMIT_SIZE = "routelimsize"
    const val LIGHT_SIZE = "lightsize"
    /** Update downloaded data by itself (offline maps, town names): "wifi" (the default), "always" (mobile data too) or "off" (#428). */
    const val DATA_AUTO = "dataauto"
    /** The phone's battery level beside the speedometer on the car screen (off unless chosen; joel941703-hash #430). */
    const val CAR_PHONE_BATTERY = "carphonebattery"
    /** Moonlight at night: a low blue light with long shadows in place of Mapbox's flat night light. */
    const val MOONLIT = "moonlit"
    /** Night looks like dusk: the map keeps the evening light at night instead of going fully dark (off to start with). */
    const val NIGHT_AS_DUSK = "nightasdusk"
    /** Light and weather (Settings > Map look): night brightness and moon strength in percent (100 as Mapbox / as first made). */
    const val NIGHT_BRIGHT = "nightbright"
    /** How bright the day map is (%), as Night brightness is for the night one: the map options panel's slider sets whichever is showing. */
    const val DAY_BRIGHT = "daybright"
    const val MOON_STR = "moonstr"
    const val SHADOWS = "shadows"
    const val SUN_REAL = "sunreal"
    const val OVERCAST = "overcast"
    const val WEATHER_LIGHT = "weatherlight"
    /** "Match my car" colours: the car's interior lighting colour, and how strong (percent). */
    const val CAR_TINT = "cartint"
    const val CAR_TINT_STR = "cartintstr"
    /** The Custom theme: the theme it starts from, day and night colours (JSON, see [CustomLook]), route width in percent, saved themes. */
    const val CUSTOM_BASE = "custombase"
    const val CUSTOM_DAY = "customday"
    const val CUSTOM_NIGHT = "customnight"
    const val CUSTOM_ROUTE_W = "customroutew"
    const val CUSTOM_SAVED = "customsaved"
    /** Arrive on your side of the road (Mapbox and offline routes). */
    const val ARRIVE_SIDE = "arriveside"
    /** Mapbox's junction pictures at motorway junctions (only shown when Mapbox has them for the account). */
    const val JUNCTION_PICS = "junctionpics"
    /** Holding on the map shows what's there first (road, limit, area), with Go and Add as a stop. */
    const val WHATS_HERE = "whatshere"
    /** The next speed limit ahead, shown small beside the current one. */
    const val NEXT_LIMIT = "nextlimit"
    /** Tall 3D flags at the destination and your stops. */
    const val FLAGS_3D = "flags3d"
    /** Belisha beacons as 3D models (on) or the flat pictures (off) (#605). */
    const val BEACONS_3D = "beacons3d"
    /** Soft shading on hillsides. */
    const val HILLSHADE = "hillshade"
    /** Where the speed limit and speedometer sit, on the side away from the cards: "bottom" (as it always was), "middle" or "top". */
    const val SPEED_POS = "speedpos"
    /** The same for the Android Auto screen: "bottom" (the bottom corner), "middle" (under the turn card; the name is from when
     *  it was the middle of the right-hand side) or "top" (top right: in the corner itself while navigating, making way while
     *  Android Auto's buttons are showing there; under those buttons otherwise). */
    const val SPEED_POS_CAR = "speedposcar"
    /** The speedometer's look on the Android Auto screen: "app" (the same as the app: the ring or the block) or "compact"
     *  (a small dark pill with the limit sign and your speed side by side, easy to tuck into a corner). */
    const val CAR_SPEED_STYLE = "carspeedstyle"
    /** Set the first time a car passes a tap on its screen to the app (not every car does): only then can the app's own
     *  buttons stand in for Android Auto's (the trip card's red button for Stop). */
    const val CAR_TAPS_SEEN = "cartapsseen"
    /** The Home and Work buttons under the search bar (the app and the Android Auto screen alike): each can be left off. */
    const val HOME_BTN = "homebtn"
    const val WORK_BTN = "workbtn"
    /** Settings > Backup: put the API keys (TomTom, Mapbox, Met Office) in the backup file too. Off unless switched on: the file is plain text. */
    const val BACKUP_KEYS = "backupkeys"
    /** Electric car: still show the Fuel (petrol station) button on the map page. */
    const val EV_SHOW_FUEL = "evshowfuel"
    /** While navigating, the notification shows the next turn (arrow, distance, road) for launchers, watches and other screens. */
    const val TURN_NOTIF = "turnnotif"
    /** What routes are planned for: "car" or "lorry" (Settings > Routes > Vehicle), and the lorry's measurements:
     *  height, width and length in cm, weight and axle weight in tonnes x 10, and whether it carries hazardous goods. */
    const val VEHICLE = "vehicle"
    /** Top speed for arrival times (GitHub #134): the number, and whether it's in "mph" or "kmh"; 0 = off. */
    const val TOP_SPEED = "top_speed"
    const val TOP_SPEED_UNIT = "top_speed_unit"
    /** Arrival times people really reach ([RealTimes]), and your own correction for short and long trips (percent). */
    const val REAL_TIMES = "realtimes"
    const val REAL_SHORT = "realshort"
    const val REAL_LONG = "reallong"
    /** The same for TomTom's times (the two above are Mapbox's; until set, these are as those). */
    const val REAL_SHORT_TT = "realshorttt"
    const val REAL_LONG_TT = "reallongtt"
    /** Who plans the routes, apart from the search: "auto", "mapbox" or "tomtom". */
    const val ROUTE_BY = "routeby"
    const val LORRY_HEIGHT = "lorryh"
    const val LORRY_WIDTH = "lorryw"
    const val LORRY_LENGTH = "lorryl"
    const val LORRY_WEIGHT = "lorryt"
    const val LORRY_AXLE = "lorryaxle"
    const val LORRY_HAZMAT = "lorryhaz"
    const val NORTH_UP_CAR = "northupcar"
    /** Stopped for 30 s: the map pulls back to a top-down view of the traffic round you. */
    const val STOPPED_OVERVIEW = "stopview"
    /** Circle the car when stopped (ZarulOfficial #376): on, after how many seconds, how fast ("slow" / "medium"), which way ("cw" / "ccw"). */
    const val ORBIT = "orbitstopped"
    const val ORBIT_AFTER = "orbitafter"
    const val ORBIT_SPEED = "orbitspeed"
    const val ORBIT_DIR = "orbitdir"
    /** Where you left the car, "lat,lon,time" (saved on the phone when Android Auto disconnects). */
    const val PARKED_SPOT = "parkedspot"
    /** When you were last driving (wall-clock ms), so "Park here" still shows if the app was closed just after you stopped (#485). */
    const val LAST_DRIVING = "lastdriving"
    /** Phone-to-car link: the pairing code, this device's part ("car" receives, "phone" sends), and the last message taken. */
    const val LINK_CODE = "linkcode"
    const val LINK_ROLE = "linkrole"
    const val LINK_LAST = "linklast"
    const val RAILFORD = "railford"
    const val REPORTS = "reports"
    /** Shared road reports (SharedReportSync): show other drivers' reports ("true"/"false"; unset: on, except in Lite mode), share
     *  your own ("yes"/"no"; unset: not asked yet), the types you've switched off, the random ID sent to the server, and the
     *  server's country rules as last received. */
    const val SHARED_SHOW = "sharedshow"
    const val SHARED_SEND = "sharedsend"
    const val SHARED_OFF = "sharedoff"
    const val SHARED_INSTALL = "sharedinstall"
    const val SHARED_RULES = "sharedrules"
    const val RESUME = "resume"
    /** The trip cut short, with its figures: see OpenTrip. */
    const val OPEN_TRIP = "open_trip"
    const val ROADFAM = "roadfam"
    const val ROUTE_ECO = "route_eco"
    const val PREFER_SIMPLE = "prefer_simple"
    const val ROUTEBACK = "routeback"
    const val ROUTEBAR = "routebar"
    const val ROUTECHEVRONS = "routechevrons"
    /** The picture of the app's icon: see AppIcon. */
    const val APP_ICON = "appicon"
    /** The round speed limit sign: see LimitArt. */
    const val LIMIT_LOOK = "limitlook"
    const val ROUTEFLOW = "routeflow"
    const val ROUTETRAFFICONLY = "routetrafficonly"
    const val ROUTEWX = "routewx"
    const val SCHOOLS = "schools"
    const val SEARCHWITH = "searchwith"
    const val SERVICESCARD = "servicescard"
    const val SKYWEATHER = "skyweather"
    /** A short buzz with taps, swipes and long presses. */
    const val HAPTICS = "haptics"
    const val SMARTVOICE = "smartvoice"
    const val SNAPROAD = "snaproad"
    const val SPEEDRING = "speedring"
    /** Settings > Speed display > Big speed limit sign: the limit sign big where the speedometer was, your speed small beside it (ole1993). */
    const val SPEED_STYLE = "speeddial"
    const val SPEED_SWAP = "speedswap"
    const val SPEEDTILT = "speedtilt"
    const val SPEEDWARN = "speedwarn"
    const val STARTPOS = "startpos"
    const val SYSDARKSEEN = "sysdarkseen"
    const val TAPSELECT = "tapselect"
    const val TERRAIN = "terrain"
    const val TUNNELDIM = "tunneldim"
    const val TURN2D = "turn2d"
    const val TURNARROWS = "turnarrows"
    const val UKSIGNS = "uksigns"
    const val UPDCHECK = "updcheck"
    const val UPDSNOOZE = "updsnooze"
    const val WRONGWAY = "wrongway"
    const val WXADVICE = "wxadvice"
    const val ZEBRAS = "zebras"
    const val ZONEWARN = "zonewarn"
    const val TT_MAP_FIX = "ttmapfix"
    const val VOICE_CHANNEL = "voicechan"
    /** The music is paused while the voice speaks, instead of lowered (bluelions25 #338: lowered, but not low enough). */
    const val VOICE_PAUSES_MUSIC = "voicepausesmusic"
    /** The voice is made into a sound file and played by the app itself, like the chimes (bluelions25 #331). */
    const val VOICE_VIA_APP = "voiceviaapp"
    /** How much louder the voice the app plays itself is made, in dB (0 to 18; Mirrrik #362). */
    const val VOICE_GAIN = "voicegain"
    /** Where the voice and chimes come out: "auto" (wherever Android sends them) or "phone" (the phone's own speaker; benkkwok #314). */
    const val VOICE_OUT = "voiceout"
    const val APP_LANG = "applang"
    const val TANKERKOENIG_KEY = "tkkey"
    /** NSW FuelCheck (Australia: New South Wales and Tasmania): the API key and secret from api.nsw.gov.au. */
    const val NSW_FUEL_KEY = "nswkey"
    /** The 3D view's tilt in degrees on a wide screen, a tall screen and Android Auto (0 = Auto, as the app chooses). */
    const val TILT_WIDE = "tiltwide"
    const val TILT_TALL = "tilttall"
    const val TILT_CAR = "tiltcar"
    /** Full screen: the status and navigation bars hidden (off keeps a head unit's own bars showing). */
    const val FULLSCREEN = "fullscreen"
    const val NSW_FUEL_SECRET = "nswsecret"
    const val VOICE_ROADS = "voiceroads"
    /** Directions that name the traffic lights or stop sign at the turn ("At the traffic lights, turn right"), on the card and in the voice. */
    const val LANDMARK_DIRS = "landmarkdirs"
    const val AVOID_TOLL_COUNTRIES = "avoid_toll_cc"
    /** Also show a route without tolls when the fastest one has them (Luís Pedro Antunes). On unless switched off. */
    const val OFFER_NO_TOLL = "offernotoll"
    /** The town or district after the road name under the arrow, looked up online from Mapbox (GitHub #513). Off unless switched on. */
    const val ROAD_AREA = "roadarea"
    const val ROAD_NAME_SIZE = "roadnamesize"
    const val CAR_ROAD_NAME_SIZE = "carroadnamesize"
    const val CAR_MODEL = "carmodel"
    const val TRAFFIC_GREEN = "trafficgreen"
    const val STOP_SIGNS = "stopsigns"
    const val EV_BATTERY_KWH = "evbatt"
    const val EV_PCT_CARD = "evpctcard"
    const val EV_CHARGE_PCT = "evcharge"
    const val EV_MIN_ARRIVE = "evminarr"
    const val EV_MIN_KW = "evminkw"
    const val EV_PROVIDERS = "evproviders"
    /** Chargers along a route: the most minutes of detour to show, 0 for the usual (#343). */
    const val EV_DETOUR_MIN = "evdetourmin"
}

/**
 * Tiny observable key/value store (Compose-aware).
 * Every key has its own state, so changing one setting only redraws the screens that actually read that setting
 * (a single shared map would redraw everything that read any setting).
 */
/**
 * The app theme (Settings › Screen › App theme), readable from anywhere, the drawing helpers included. All [Prefs] share one set of
 * values, so any of them will do. Reading [rich] while drawing a screen redraws it when the setting changes.
 */
internal object AppLook {
    @Volatile var prefs: Prefs? = null
    // (the App themes Horizon, M3E Extended and AMOLED are gone from the settings: the colours are picked as presets now, ThemePreset.kt)
    val rich: Boolean get() = false
    /** "M3E Extended": Material 3 Expressive shapes and motion, in the phone's own Material You colours. */
    // (AMOLED is M3E Extended on pure black, so everything M3E does applies to it too)
    val m3e: Boolean get() = false
    /** "AMOLED": always dark, with pure black cards and backgrounds. */
    val amoled: Boolean get() = false
    /** The line round the cards of the dark presets, and what the card along the bottom does (see [PreferenceKeys.BOTTOM_CARD]). */
    val edges: Boolean get() = prefs?.b(PreferenceKeys.CARD_EDGES, true) != false
    val bottomCard: String get() = prefs?.s(PreferenceKeys.BOTTOM_CARD, "square") ?: "square"
    /** The colours the app is in. */
    val preset: ThemePreset get() = prefs?.let { ThemePresets.current(it) } ?: ThemePresets.blue
    /** The springy Material 3 Expressive movement (Settings, My M3E extras). */
    val anim: Boolean get() = prefs?.b(PreferenceKeys.ANIMATIONS, true) != false
}

class Prefs(ctx: Context) {
    private val sp = ctx.applicationContext.getSharedPreferences("drive_launcher", Context.MODE_PRIVATE)
    // values written often while driving (the "carry on with this trip" note, every 20 s) live in a small file of their own: saved
    // in the main file, each write rewrote every setting, past trip and familiar road there too
    private val spOften = ctx.applicationContext.getSharedPreferences("drive_launcher_often", Context.MODE_PRIVATE)
    // one set of values for the whole app: the phone's screen, the Android Auto screen and the services all see a change at once
    private val raw: HashMap<String, String> = synchronized(LOCK) {
        RAW ?: HashMap<String, String>().apply {
            sp.all.forEach { (k, v) -> put(k, v.toString()) }
            spOften.all.forEach { (k, v) -> put(k, v.toString()) }
        }.also { RAW = it }
    }
    private val states get() = STATES
    init { DeviceClass.init(ctx); AppLook.prefs = this; ForkDefaults.renew(this) }

    private companion object {
        val LOCK = Any()
        /** The API keys: only in a backup when asked for. */
        /** Kept in the small, often-written file (see spOften). */
        val OFTEN_KEYS = setOf(PreferenceKeys.RESUME, PreferenceKeys.OPEN_TRIP)
        val SECRET_KEYS = setOf(PreferenceKeys.API_KEY, PreferenceKeys.MAPBOX_TOKEN, PreferenceKeys.GOOGLE_API_KEY, PreferenceKeys.METOFFICE_KEY,
            PreferenceKeys.LIVE_KEY, PreferenceKeys.LIVE_NOW, PreferenceKeys.LIVE_GONE,
            // (the random ID for shared reports: two phones restored from one backup shouldn't look like one phone to the server)
            PreferenceKeys.SHARED_INSTALL)
        var RAW: HashMap<String, String>? = null
        val STATES = HashMap<String, MutableState<String?>>()
    }

    /**
     * What this version has settled: read as this wherever it's asked for, whatever was set before (or comes with a backup). The
     * original's code for it stays, so nothing that leans on it breaks, but there's no setting left.
     */
    private object Settled {
        private val off = listOf(PreferenceKeys.NIGHT_AS_DUSK, PreferenceKeys.MOONLIT, PreferenceKeys.SHADOWS, PreferenceKeys.SUN_REAL, "buildings3d", PreferenceKeys.FACADES, PreferenceKeys.LANDMARKS3D,
            PreferenceKeys.TERRAIN, PreferenceKeys.HILLSHADE, PreferenceKeys.TREES, PreferenceKeys.CLEARVIEW, PreferenceKeys.TAPSELECT, PreferenceKeys.NIGHTSKY, PreferenceKeys.STOPPED_OVERVIEW, PreferenceKeys.ORBIT,
            PreferenceKeys.SPEEDTILT, PreferenceKeys.WX_RAIN, PreferenceKeys.WX_SNOW, PreferenceKeys.WX_FOG, PreferenceKeys.SKYWEATHER, PreferenceKeys.OVERCAST, PreferenceKeys.WEATHER_LIGHT, PreferenceKeys.RAIN_RADAR,
            PreferenceKeys.POI_EV, PreferenceKeys.ALPR_CAMS, PreferenceKeys.ZEBRAS, PreferenceKeys.BEACONS_3D, PreferenceKeys.FURNITURE3D, PreferenceKeys.LAMPS,
            PreferenceKeys.FLAGS_3D, PreferenceKeys.RIBBON, PreferenceKeys.ROUTEFLOW, PreferenceKeys.ARROW_SIDE,
            // (driving: the old pop-ups and speed warnings, and what isn't used on a phone in its holder)
            PreferenceKeys.ALL_POPUPS, PreferenceKeys.CAM_POPUP, PreferenceKeys.FLASH_OVER, PreferenceKeys.LIMIT_SOUNDS, PreferenceKeys.SAY_SLOW_DOWN, PreferenceKeys.BG_SPEED_ALERT, PreferenceKeys.LIMITCHANGE,
            PreferenceKeys.POLICE_WARN, PreferenceKeys.WRONGWAY, PreferenceKeys.ZONEWARN, PreferenceKeys.BREAKREMIND, PreferenceKeys.POLICEALERTS, PreferenceKeys.SHARED_SHOW, PreferenceKeys.PREDICT, PreferenceKeys.AUTO_START_ROUTE,
            PreferenceKeys.CINEMATIC, PreferenceKeys.FLYOVER, PreferenceKeys.AVOIDZONES, PreferenceKeys.ROUTE_ECO, PreferenceKeys.AVOID_TRAIN, PreferenceKeys.ARRIVE_SIDE, PreferenceKeys.CLOSE_VIEW, PreferenceKeys.SERVICESCARD,
            PreferenceKeys.HAZARDRADAR, PreferenceKeys.SHEET_BAR_FULL, PreferenceKeys.SHEET_NEXT_STOP, PreferenceKeys.SHEET_CHIPS, PreferenceKeys.SHEET_FUEL, PreferenceKeys.SHEET_ALL_NOTICES, PreferenceKeys.RAIL_REACH, PreferenceKeys.UKSIGNS,
            PreferenceKeys.LIVECARD, PreferenceKeys.ROUTEBACK, PreferenceKeys.VOICE_PAUSES_MUSIC, PreferenceKeys.CRUISE_HEADING, PreferenceKeys.DRIVESIMPLE, PreferenceKeys.CLOCK_MAP, PreferenceKeys.DRIVELOCK, PreferenceKeys.MEDIA_BAR,
            // (the screen and the system: what the phone does itself, the original's updates, and what was only for finding faults)
            PreferenceKeys.DIMNIGHT, PreferenceKeys.DIMTUNNEL, PreferenceKeys.UPDCHECK, PreferenceKeys.SPEED_SWAP, "perfmeter", PreferenceKeys.HD_LANE_DIAGNOSTICS, PreferenceKeys.GLASS)
        private val on = listOf(PreferenceKeys.STREET_CASE, PreferenceKeys.TURN2D, PreferenceKeys.RAIN_EFFECTS, PreferenceKeys.ROUTEWX, PreferenceKeys.WHATS_HERE, PreferenceKeys.BLEND_TRAFFIC, PreferenceKeys.SNAPROAD,
            PreferenceKeys.SPEEDWARN, "roadworkswarn", PreferenceKeys.SMARTVOICE, PreferenceKeys.SEARCH_BOTTOM, PreferenceKeys.CRUISE, PreferenceKeys.TUNNELDIM, PreferenceKeys.KEEPON, PreferenceKeys.SHOW_LIMITS, PreferenceKeys.MAPSPEED, PreferenceKeys.PORTRAIT_SHEET)
        val all: Map<String, String> = off.associateWith { "false" } + on.associateWith { "true" } + mapOf(PreferenceKeys.HD_ROADS to "off", PreferenceKeys.LOCATOR to "m3e", PreferenceKeys.MAP_STYLE to "mapbox", PreferenceKeys.ALT_ROUTE_COLOUR to "#C4D9E6", PreferenceKeys.ARROW_COLOUR to "#F2F2F6", PreferenceKeys.ROUTE_COLOUR to "", PreferenceKeys.BEAM to "false",
            PreferenceKeys.VEHICLE to "car", PreferenceKeys.THEN_MODE to "off", PreferenceKeys.ALERT_TOP_SPEED to "0", PreferenceKeys.TRAFFIC_WARNING to "5", PreferenceKeys.SHARED_SEND to "no", PreferenceKeys.PIECES_COUNT to "3", PreferenceKeys.BRIGHT to "100", PreferenceKeys.SPEED_POS to "bottom", PreferenceKeys.CLOCK to "auto", PreferenceKeys.OFF_MAP to "auto")
    }

    private fun state(k: String): MutableState<String?> = synchronized(LOCK) { states.getOrPut(k) { mutableStateOf(raw[k]) } }

    /** Designs that are gone: whoever had one gets the standard one. */
    private object Gone {
        val all = mapOf(PreferenceKeys.TURN_DESIGN to setOf("stock"), PreferenceKeys.SPEED_STYLE to setOf("stock", "level", "round"), PreferenceKeys.TRIP_HUD to setOf("r"), PreferenceKeys.TRIP_BAR to setOf("compact", "original"),
            PreferenceKeys.ROUTE_LOOK to setOf("stock"), PreferenceKeys.START_LOOK to setOf("stock"), PreferenceKeys.SEARCH_LOOK to setOf("stock"), PreferenceKeys.FIND_LOOK to setOf("stock"), PreferenceKeys.FUEL_TYPE to setOf("EV", "E85", "LPG"))
    }
    private fun kept(k: String): String? = state(k).value?.takeIf { v -> Gone.all[k]?.contains(v) != true }

    fun s(k: String, d: String) = Settled.all[k] ?: kept(k) ?: ForkDefaults.of(this, k) ?: d
    fun b(k: String, d: Boolean) = (Settled.all[k] ?: state(k).value ?: ForkDefaults.of(this, k))?.toBooleanStrictOrNull() ?: d
    /** Whether [k] was ever set here (or came with a backup). */
    fun has(k: String): Boolean = state(k).value != null
    fun i(k: String, d: Int) = (Settled.all[k] ?: state(k).value ?: ForkDefaults.of(this, k))?.toIntOrNull() ?: d
    fun f(k: String, d: Float) = state(k).value?.toFloatOrNull() ?: d

    /** Settings › Turn card colour: what you picked, or with none picked blue in the Horizon theme and the road signs' colours in Classic. */
    fun turnCardColour(): String = s(PreferenceKeys.TURN_CARD_COLOUR, "signs")

    /**
     * Everything as JSON text (settings, saved places, logs...). The API keys go in only with [includeKeys] (Settings > Backup >
     * Include API keys): the file is plain text, so they're left out unless asked for.
     */
    fun exportJson(includeKeys: Boolean = false): String = synchronized(LOCK) {
        val o = JSONObject()
        raw.forEach { (k, v) -> if (includeKeys || k !in SECRET_KEYS) o.put(k, v) }
        o.toString(2)
    }

    /** How many settings and lists are kept here. */
    fun count(): Int = synchronized(LOCK) { raw.size }

    /** Restores values from [exportJson] output; validates the complete file before changing settings. */
    fun importJson(text: String, before: () -> Unit = {}): Int {
        require(text.isNotBlank() && text.length <= 24 * 1024 * 1024) { "Backup is empty or too large" }
        val o = JSONObject(text)
        // Parse and validate everything first, so a malformed backup can never leave half the settings restored.
        val pending = LinkedHashMap<String, String>()
        val keys = o.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            require(k.isNotBlank() && k.length <= 200) { "Invalid setting name" }
            val value = o.get(k)
            require(value !is JSONObject && value !is org.json.JSONArray) { "Invalid setting value" }
            val text0 = if (value == JSONObject.NULL) "" else value.toString()
            // API keys are restored when the backup has them (it was made with "Include API keys"); an empty one in the file
            // never wipes a key that's already set here
            if (k in SECRET_KEYS && text0.isBlank()) continue
            pending[k] = text0
        }
        before()
        pending.forEach { (k, v) -> put(k, v) }
        return pending.size
    }

    /** Takes [keys] back to what the app starts with. */
    fun clear(keys: Collection<String>) {
        val e = sp.edit()
        for (k in keys) { synchronized(LOCK) { raw.remove(k) }; state(k).value = null; e.remove(k) }
        e.apply()
    }

    fun put(k: String, v: Any) {
        val s = v.toString()
        // nothing changed: no disk write and nothing on screen is redrawn
        synchronized(LOCK) { if (raw[k] == s) return; raw[k] = s }
        state(k).value = s
        if (k in OFTEN_KEYS) {
            spOften.edit().putString(k, s).apply()
            // (moved over from the main file the first time it's written)
            if (sp.contains(k)) sp.edit().remove(k).apply()
        } else sp.edit().putString(k, s).apply()
    }
}

/**
 * The map source: whatever was picked in Settings; until something is picked, TomTom once a TomTom key has been entered
 * (otherwise this build's default).
 */
fun Prefs.mapSource(): String = when {
    // Horizon Maps on Play: the free version is OpenStreetMap's map; Plus is Mapbox's (TomTom's map tiles can't go through the key
    // server, so a TomTom choice shows Mapbox's)
    Plus.free -> "osm"
    Plus.offered -> s(PreferenceKeys.MAP_STYLE, BuildConfig.DEFAULT_MAP).let { if (it == "osm") "osm" else "mapbox" }
    else -> {
        // Left on automatic, the map follows the keys: Mapbox's when a Mapbox token is entered (whatever else is), TomTom's when
        // there is only a TomTom key, and OpenStreetMap's, which needs no key, when there is neither. Something picked in Settings
        // is used while it can work; a map whose key isn't there falls back the same way, so the map is never left empty
        val hasToken = MapboxRest.looksValid(MapboxRest.clean(s(PreferenceKeys.MAPBOX_TOKEN, "")))
        val hasTomTom = s(PreferenceKeys.API_KEY, "").ifBlank { BuildConfig.TOMTOM_API_KEY }.trim().let { it.isNotEmpty() && !it.startsWith("YOUR_") }
        val auto = if (hasToken) "mapbox" else if (hasTomTom) "tomtom" else "osm"
        when (s(PreferenceKeys.MAP_STYLE, "").let { if (it == "google") "mapbox" else it }) {
            "" -> auto
            "osm" -> "osm"
            "mapbox" -> if (hasToken) "mapbox" else auto
            "tomtom" -> if (hasTomTom) "tomtom" else auto
            else -> auto
        }
    }
}

/**
 * Saves the Mapbox token. When a token that works has just been added (there wasn't one), the map goes back to automatic, which is
 * Mapbox's map whatever other key is entered, even if OpenStreetMap or TomTom's had been picked while there was no key.
 */
fun Prefs.setMapboxToken(raw: String) {
    val t = MapboxRest.clean(raw)
    val had = MapboxRest.looksValid(MapboxRest.clean(s(PreferenceKeys.MAPBOX_TOKEN, "")))
    put(PreferenceKeys.MAPBOX_TOKEN, t)
    if (!had && MapboxRest.looksValid(t)) put(PreferenceKeys.MAP_STYLE, "")
}

/**
 * Once, on the first start after updating from a Horizon Nav from before the Mapbox map: switch the map to Mapbox (the old
 * TomTom / OpenStreetMap / Google choice was for the old map engine) and drop the Google key, which nothing uses now. Your places,
 * keys, settings and downloaded packs are all kept.
 */
fun Prefs.migrateToMapbox() {
    // a short prompt for the Mapbox key shows once after this update (new installs get it in setup instead, which clears it)
    if (!b(PreferenceKeys.MAPBOX_PROMPTED, false)) { put(PreferenceKeys.MAPBOX_PROMPT, true); put(PreferenceKeys.MAPBOX_PROMPTED, true) }
    if (!b(PreferenceKeys.MAPBOX_MIGRATED, false)) {
        put(PreferenceKeys.MAP_STYLE, "mapbox")
        put(PreferenceKeys.GOOGLE_API_KEY, "")
        put(PreferenceKeys.MAPBOX_MIGRATED, true)
    }
    // Once: adding a TomTom key used to switch the map to TomTom's flat map by itself, so the 3D buildings, models and lane
    // markings all vanished the moment people added their keys. Put those maps back to Mapbox (TomTom's map can still be picked
    // in Settings > Map; from now on the key is only used for search, routes and traffic).
    if (!b(PreferenceKeys.TT_MAP_FIX, false)) {
        if (s(PreferenceKeys.MAP_STYLE, "") == "tomtom") put(PreferenceKeys.MAP_STYLE, "mapbox")
        put(PreferenceKeys.TT_MAP_FIX, true)
    }
}

/**
 * Where the speedometer sits on the Android Auto screen, as one choice: "bl" / "br" (a bottom corner), "middle" (under the turn
 * card) or "top" (the top right corner). It's kept as two settings (SPEED_POS_CAR, and CAR_SPEED_SIDE for which bottom corner),
 * which used to be two separate choices in Settings, one of which did nothing unless the other was on Bottom.
 */
fun Prefs.carSpeedSpot(): String = when (s(PreferenceKeys.SPEED_POS_CAR, "bottom")) {
    "middle" -> "middle"
    "top", "corner" -> "top"
    // ("auto": away from the trip card, which is on the right only when it's been put there)
    else -> when (s(PreferenceKeys.CAR_SPEED_SIDE, "auto")) { "left" -> "bl"; "right" -> "br"; else -> if (s(PreferenceKeys.CAR_TRIP_POS, "auto") == "right") "bl" else "br" }
}

fun Prefs.setCarSpeedSpot(spot: String) {
    when (spot) {
        "bl" -> { put(PreferenceKeys.SPEED_POS_CAR, "bottom"); put(PreferenceKeys.CAR_SPEED_SIDE, "left") }
        "br" -> { put(PreferenceKeys.SPEED_POS_CAR, "bottom"); put(PreferenceKeys.CAR_SPEED_SIDE, "right") }
        else -> put(PreferenceKeys.SPEED_POS_CAR, spot)
    }
}

/** Saves a TomTom key. (It's used for search, routes and traffic; it no longer switches the map to TomTom's.) */
fun Prefs.setApiKey(k: String) {
    put(PreferenceKeys.API_KEY, k.trim())
}

/** The locator setting as the map takes it: its style and colour ("model" takes "<arrow|car>|<colour>"). */
fun Prefs.locatorSpec(): Pair<String, String> {
    val loc = locatorStyle()
    return when (loc) {
        "custom" -> loc to (s(PreferenceKeys.LOCATOR_IMAGE, "0") + "|" + (if (b(PreferenceKeys.LOCATOR_IMAGE_TURNS, true)) "1" else "0") + "|" + (if (b(PreferenceKeys.LOCATOR_IMAGE_CIRCLE, false)) "1" else "0") + "|" + (if (b(PreferenceKeys.LOCATOR_IMAGE_CLEAR, true)) "1" else "0"))
        "model" -> {
            // (your own model, but none saved: the arrow)
            val shape = s(PreferenceKeys.MODEL_SHAPE, "arrow").let { if (it == "own" && s(PreferenceKeys.OWN_MODEL, "").isBlank()) "arrow" else it }
            val carLike = shape != "arrow"
            loc to (shape + "|" + s(if (carLike) PreferenceKeys.CAR_COLOUR else PreferenceKeys.ARROW_COLOUR, if (carLike) "#F4F5F7" else "#F2F2F6") +
                "|" + (if (b(PreferenceKeys.MODEL_GLOW, true)) "1" else "0") +
                // your own model: its turn and which copy of the file
                (if (shape == "own") "|" + s(PreferenceKeys.MODEL_TURN, "0") + "|" + s(PreferenceKeys.OWN_MODEL, "").substringBefore('|') else ""))
        }
        "m3e" -> loc to (s(PreferenceKeys.ARROW_SHAPE, "a") + "|" + s(PreferenceKeys.ARROW_EDGE, "15"))
        "car" -> loc to s(PreferenceKeys.CAR_COLOUR, "#F4F5F7")
        else -> loc to s(PreferenceKeys.ARROW_COLOUR, "#F2F2F6")
    }
}

/** Android Auto: how much smaller the arrow goes on a small screen, 1 on a big one (#367). Set by CarNav when the screen size is known. */
@Volatile var carScreenFit: Float = 1f

/**
 * The arrow's size on the Android Auto map: the app's arrow size, normalised for the smaller car surface (so the main app's
 * default doesn't make an enormous arrow there), times the car screen's own "Navigation arrow size".
 */
fun Prefs.carArrowScale(): Float =
    carScreenFit * ((s(PreferenceKeys.ARROW_PERCENT, PreferenceKeys.ARROW_PERCENT_DEFAULT.toString()).toIntOrNull() ?: PreferenceKeys.ARROW_PERCENT_DEFAULT) / 100f).coerceIn(0.6f, 5f) * 0.9f * (i(PreferenceKeys.CAR_ARROW_SIZE, 100).coerceIn(30, 180) / 100f)

/** Settings > Map > Map detail: "full", "lite" or "lightest" (this version has "lite" and, with more names on it, "labels"). */
fun Prefs.mapDetail(): String = if (s(PreferenceKeys.MAP_DETAIL, "lite") == "labels") "labels" else "lite"

/** Your arrow: the real 3D model on a strong device, the 3D arrow (a picture of a 3D shape) on a weaker one, until you choose. */
// (the Horizon theme starts with the flat arrow, drawn as the big blue one in Mapbox's demo; a locator you've picked is kept)
fun Prefs.locatorStyle(): String = s(PreferenceKeys.LOCATOR, "m3e")


/** Whether Mapbox's HD roads are wanted: the setting, or by itself only in the UK (elsewhere they could hide the ordinary streets). */
fun hdRoadsWanted(prefs: Prefs, country: String): Boolean = when (prefs.s(PreferenceKeys.HD_ROADS, "auto")) {
    "on" -> true
    "off" -> false
    else -> country.isBlank() || country.equals("GB", true)
}

/**
 * The weather code as the map shows it (rain or snow falling, the fog wash, the haze to the horizon): a kind switched off in
 * Settings > Weather is shown as plain overcast instead. (The light and weather advice still follow the real weather.)
 */
fun Prefs.mapWeather(code: Int?): Int? {
    val c = code ?: return null
    val off = when (c) {
        45, 48 -> !b(PreferenceKeys.WX_FOG, true)
        in 71..77, 85, 86 -> !b(PreferenceKeys.WX_SNOW, true)
        in 51..67, in 80..82, in 95..99 -> !b(PreferenceKeys.WX_RAIN, true)
        else -> false
    }
    return if (off) 3 else c
}

// ---- lanes (Settings > Navigation > Lanes)
/** How a warning makes itself heard: the tone, the voice, both or neither (the card and the map show it either way). */
fun Prefs.warnHow(key: String): String = s(key, "both")
fun Prefs.warnTone(key: String): Boolean = warnHow(key).let { it == "both" || it == "chime" }
fun Prefs.warnSays(key: String): Boolean = warnHow(key).let { it == "both" || it == "voice" }

fun Prefs.laneLevel(): String = s(PreferenceKeys.LANE_LEVEL, "main")
fun Prefs.laneKinds(road: LaneRules.Road): Set<String> = s(PreferenceKeys.LANE_KINDS + road.key, "").let { if (it.isEmpty()) LaneRules.usual(road) else it.split(",").toSet() }
fun Prefs.laneLeast(road: LaneRules.Road): Int = i(PreferenceKeys.LANE_LEAST + road.key, LaneRules.USUAL_LANES)
fun Prefs.laneFrom(road: LaneRules.Road): Int = i(PreferenceKeys.LANE_FROM + road.key, road.from).coerceIn(200, 3000)
