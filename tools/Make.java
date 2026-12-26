import com.unciv.UncivGame;
import com.unciv.logic.*;
import com.unciv.logic.city.City;
import com.unciv.logic.civilization.*;
import com.unciv.logic.files.*;
import com.unciv.logic.map.*;
import com.unciv.logic.map.tile.*;
import com.unciv.logic.map.mapunit.MapUnit;
import com.unciv.models.metadata.*;
import com.unciv.models.ruleset.*;
import com.badlogic.gdx.files.FileHandle;
import java.util.*;

public class Make {
  static final int W=46, H=34;
  static final double LON0=11, LON1=48.5, LAT0=41.5, LAT1=61.5;
  static TileMap map; static Ruleset rules;
  static Map<Tile,double[]> geo = new LinkedHashMap<>();
  static final String G="Germany", R="Russia";

  static double[][] poly(double... v){double[][] p=new double[v.length/2][];for(int i=0;i<p.length;i++)p[i]=new double[]{v[2*i],v[2*i+1]};return p;}
  static boolean in(double[][] p,double x,double y){boolean c=false;for(int i=0,j=p.length-1;i<p.length;j=i++)if((p[i][1]>y)!=(p[j][1]>y)&&x<(p[j][0]-p[i][0])*(y-p[i][1])/(p[j][1]-p[i][1])+p[i][0])c=!c;return c;}
  static double dist(double[][] l,double x,double y){double best=1e9;for(int i=0;i+1<l.length;i++){double ax=(l[i][0]-x)*.6,ay=l[i][1]-y,bx=(l[i+1][0]-x)*.6,by=l[i+1][1]-y,dx=bx-ax,dy=by-ay;double t=Math.max(0,Math.min(1,-(ax*dx+ay*dy)/(dx*dx+dy*dy+1e-9)));best=Math.min(best,Math.hypot(ax+t*dx,ay+t*dy));}return best;}

  static final double[][][] SEAS={
    // Baltic, Gulf of Finland, Gulf of Riga
    poly(11,54.0,14,54.0,16.5,54.5,18.5,54.8,19.6,54.4,20.0,54.95,21,55.3,21,57,22.4,57.6,23.2,57.1,24.1,57.1,24.4,58.2,23.5,58.5,23.4,59.2,25,59.5,28,59.5,30.1,59.85,30.1,60.2,28,60.6,25,60.15,22.5,60.0,21.3,60.8,21.3,62,17.5,62,17.3,61,19,60,18.8,59.3,16.8,58.3,16.3,56.5,14.5,56.0,13,55.4,12.6,56.2,11,57.5,11,55.5),
    // Black Sea
    poly(27.6,43.0,28.7,43.8,29.7,45.2,30.8,46.5,32,46.4,33.5,46.1,32.6,45.3,33.5,44.4,35.3,45.0,36.6,45.2,37.3,44.9,39,43.9,41.6,42.3,41,41,29,41,28,42),
    // Azov
    poly(35,45.6,35,46.3,37,46.9,39.3,47.2,38.5,46.3,37.5,45.4,36,45.5),
    // Caspian
    poly(49,46.7,47.2,45.0,46.8,44.2,47.6,43.2,48,42.2,49,41,50,47),
    // Adriatic
    poly(11,45.3,12.5,45.6,13.8,45.7,15,44.8,17,43.2,19,41.8,19,41,11,41),
    // Lake Ladoga, Lake Onega, Lake Peipus
    poly(31,59.9,33,60.1,32.8,61.0,31,61.7,30.2,61.0),
    poly(34.6,61.0,36,61.0,35.6,62,34.5,62),
    poly(27.2,58.2,28,58.1,27.8,59.0,27.0,58.9)};

  static final double[][][] RIVERS={
    poly(19,49.7,19.9,50.05,21.8,50.6,21.2,51.6,21.0,52.25,18.7,52.9,18.9,54.4),           // Vistula
    poly(18.3,50.0,17,51.1,15,52.1,14.6,52.8,14.3,53.8),                                    // Oder
    poly(16,48.3,19,47.8,19,45.8,20.5,44.8,22.7,44.6,25,43.7,27,44.1,28.2,45.4,29.7,45.2),  // Danube
    poly(32,55.6,32.0,54.8,30.4,54.5,30.3,53.0,30.5,50.5,32,49.4,35,48.45,35.1,47.8,32.6,46.6), // Dnieper
    poly(23.8,50.8,23.7,52.1,21.0,52.45),                                                   // Bug
    poly(23.9,53.7,23.9,54.9,21.3,55.3),                                                    // Neman
    poly(31,56.8,29,55.3,27,55.8,24.1,56.95),                                               // Daugava
    poly(26,48.6,28,48.2,29.5,47,30.3,46.3),                                                // Dniester
    poly(38.3,54,39.2,51.7,40.5,50,43,49.5,43.5,48.7,41,47.5,39.7,47.2),                     // Don
    poly(34,57,36,56.8,38.5,57.8,40,57.6,44,56.3,47.5,56.2,48.5,54.5,47,51.5,45,49.5,44.5,48.7,46,47.5,47.8,46) };

  static final double[][] CARPATHIANS=poly(18.5,49.3,20,49.2,22,49.2,23.5,48.6,24.8,47.7,25.8,46.5,26.2,45.7,24.5,45.4,23,45.3);
  static final double[][] CAUCASUS=poly(39,43.9,41.5,43.3,43.5,42.9,45.5,42.5,47.5,41.7);
  static final double[][] ALPS=poly(11,47.1,13,47.1,14.8,47.4);
  static final double[][] BALKAN=poly(15.5,44.8,18,43.6,20,42.5,23,42.7,25.5,42.7);

  static Tile near(double lon,double lat){Tile b=null;double bd=1e9;for(Map.Entry<Tile,double[]> e:geo.entrySet()){double d=Math.hypot((e.getValue()[0]-lon)*.6,e.getValue()[1]-lat);if(d<bd){bd=d;b=e.getKey();}}return b;}
  static void terrain(Tile t,String base,String... f){t.setBaseTerrain(rules.getTerrains().get(base));for(String s:f)t.addTerrainFeature(s);t.setTerrainTransients();}
  static String bt(Tile t){try{var f=Tile.class.getDeclaredField("baseTerrain");f.setAccessible(true);return (String)f.get(t);}catch(Exception e){throw new RuntimeException(e);}}
  static boolean water(Tile t){return bt(t).equals("Coast")||bt(t).equals("Ocean")||bt(t).equals("Lakes");}

  static String side(double x,double y){
    if(y>60.0&&x>=21&&x<30) return G;                    // Finland
    if(y>59.5&&x>=21&&x<28.5&&y>60) return G;
    if(y>60.6&&x>=30) return R;
    if(x<19&&y>55.3) return null;                        // Sweden
    if(y>55.7) return x>=21?R:G;
    if(y<43.8&&x<30) return null;                        // neutral Balkans, Turkey
    if(y<42.2&&x<42) return null;
    double[][] f=poly(21.0,55.7,22.7,54.4,23.3,52.8,23.8,52.1,23.8,50.8,22.7,49.7,22.7,49.0,24.8,48.1,26.6,48.3,28.2,46.6,28.4,45.5,29.6,45.0,30,43);
    double bx=30; for(int i=0;i+1<f.length;i++){double[] a=f[i],b=f[i+1]; if(y<=a[1]&&y>=b[1]){bx=a[0]+(b[0]-a[0])*(a[1]-y)/(a[1]-b[1]+1e-9);break;}}
    return x<bx?G:R;
  }

  static double cross(double[] a,double[] b,double[] c){return (b[0]-a[0])*(c[1]-a[1])-(b[1]-a[1])*(c[0]-a[0]);}
  static boolean cut(double[] a,double[] b,double[] c,double[] d){return cross(a,b,c)*cross(a,b,d)<0&&cross(c,d,a)*cross(c,d,b)<0;}

  static void buildMap(){
    map=new TileMap(W,H,rules,false);
    int minC=1000,maxC=-1000,minR=1000,maxR=-1000;
    for(Tile t:map.getValues()){int c=HexMath.INSTANCE.getColumn(t.getPosition()),r=HexMath.INSTANCE.getRow(t.getPosition());minC=Math.min(minC,c);maxC=Math.max(maxC,c);minR=Math.min(minR,r);maxR=Math.max(maxR,r);}
    for(Tile t:map.getValues()){int c=HexMath.INSTANCE.getColumn(t.getPosition());int tr=t.getPosition().getX()+t.getPosition().getY();
      int minTr=2*minR, maxTr=2*maxR+1;
      geo.put(t,new double[]{LON0+(LON1-LON0)*(c-minC)/(double)(maxC-minC), LAT0+(LAT1-LAT0)*(tr-minTr)/(double)(maxTr-minTr)});}
    Random rnd=new Random(1941);
    for(Tile t:geo.keySet()){double x=geo.get(t)[0],y=geo.get(t)[1];
      boolean sea=false;for(double[][] s:SEAS) if(in(s,x,y)) sea=true;
      if(sea){terrain(t,"Ocean");continue;}
      double n=rnd.nextDouble();
      if(dist(CAUCASUS,x,y)<.45||(dist(CARPATHIANS,x,y)<.3&&n<.5)||(dist(ALPS,x,y)<.45)) {terrain(t,"Mountain");continue;}
      String base = y>50?"Grassland":"Plains";
      if(x>43&&y<47.5) base = n<.5?"Desert":"Plains";
      if(y>59.5&&n<.4) base="Tundra";
      terrain(t,base);
      if(dist(CARPATHIANS,x,y)<.9||dist(CAUCASUS,x,y)<1.1||dist(BALKAN,x,y)<1.0||dist(ALPS,x,y)<1.2){terrain(t,base.equals("Desert")?"Plains":base,"Hill");if(rnd.nextDouble()<.35)t.addTerrainFeature("Forest");}
      else if(x>24.5&&x<30.5&&y>51.3&&y<52.8&&n<.75) terrain(t,"Grassland","Marsh");
      else if(y>56&&n<.55) t.addTerrainFeature("Forest");
      else if(y>53&&n<.3) t.addTerrainFeature("Forest");
      else if(y>50&&n<.14) t.addTerrainFeature("Forest");
      else if(n>.93&&!base.equals("Desert")) t.addTerrainFeature("Hill");
      t.setTerrainTransients();
    }
    for(Tile t:geo.keySet()) if(water(t)) for(Tile o:(Iterable<Tile>)()->t.getNeighbors().iterator()) if(!water(o)){terrain(t,"Coast");break;}
    for(Tile a:geo.keySet()) for(Tile b:(Iterable<Tile>)()->a.getNeighbors().iterator()){
      if(water(a)||water(b))continue;
      for(double[][] l:RIVERS) for(int i=0;i+1<l.length;i++) if(cut(geo.get(a),geo.get(b),l[i],l[i+1])) a.setConnectedByRiver(b,true,false);}
    map.assignContinents(TileMap.AssignContinentsMode.Assign);
  }

  static Object[][] CITIES={
    {"Berlin",G,13.4,52.5,12},{"Breslau",G,17.0,51.0,7},{"Konigsberg",G,20.5,54.6,6},{"Warsaw",G,21.0,52.2,8},{"Krakow",G,19.9,50.0,6},
    {"Prague",G,14.4,50.1,7},{"Vienna",G,16.4,48.2,8},{"Budapest",G,19.1,47.4,6},{"Bucharest",G,26.1,44.6,7},{"Helsinki",G,24.9,60.6,5},
    {"Moscow",R,37.6,55.75,14},{"Leningrad",R,30.6,59.5,10},{"Riga",R,24.3,56.7,5},{"Vilnius",R,25.3,54.7,4},{"Minsk",R,27.8,53.8,6},
    {"Smolensk",R,32.0,54.8,5},{"Lvov",R,24.4,49.8,5},{"Kiev",R,30.5,50.4,8},{"Odessa",R,30.6,46.8,6},{"Sevastopol",R,33.8,44.9,4},
    {"Dnepropetrovsk",R,35.0,48.4,6},{"Kharkov",R,36.3,50.0,7},{"Stalino",R,37.8,48.0,6},{"Rostov",R,39.8,47.5,5},{"Voronezh",R,39.2,51.7,5},
    {"Stalingrad",R,44.3,48.7,6},{"Gorky",R,44.0,56.3,7}};

  public static void main(String[] args) throws Exception {
    UncivGame game=new UncivGame(true); UncivGame.Companion.setCurrent(game);
    GameSettings s=new GameSettings(); s.setShowTutorials(false); s.setTurnsBetweenAutosaves(100000); game.setSettings(s);
    RulesetCache.INSTANCE.loadRulesets(true,true);
    rules=RulesetCache.INSTANCE.get("Civ V - Gods & Kings");
    buildMap();
    for(Object[] c:CITIES){Tile t=near((double)c[2],(double)c[3]); if(water(t)) throw new Exception("water city "+c[0]); if(bt(t).equals("Mountain")) terrain(t,"Plains"); t.removeTerrainFeatures(); t.setTerrainTransients();}
    map.addStartingLocation(G,near(13.4,52.5),TileMap.StartingLocation.Usage.Player); map.addStartingLocation(R,near(37.6,55.75),TileMap.StartingLocation.Usage.Player);
    map.setDescription("Operation Barbarossa - Eastern Europe, 1941");
    new java.io.File("out/maps").mkdirs();
    FileHandle mapFile=new FileHandle("out/maps/Eastern Europe 1941");
    MapParameters mp=map.getMapParameters(); mp.setName("Eastern Europe 1941"); mp.setShape("Rectangular"); mp.setType("Custom");
    mp.setMapSize(new MapSize(W,H));
    mapFile.writeString(MapSaver.INSTANCE.mapToSavedString(map),false,"UTF-8");

    GameParameters gp=new GameParameters();
    gp.setDifficulty("Prince"); gp.setNumberOfCityStates(0); gp.setMinNumberOfCityStates(0); gp.setMaxNumberOfCityStates(0);
    gp.setNoBarbarians(true); gp.setNuclearWeaponsEnabled(false); gp.setMaxTurns(1500); gp.setStartingEra("Ancient era");
    gp.setVictoryTypes(new ArrayList<>(List.of("Domination")));
    ArrayList<Player> players=new ArrayList<>(); players.add(new Player(G,PlayerType.Human,"")); players.add(new Player(R,PlayerType.AI,"")); gp.setPlayers(players);
    GameSetupInfo info=new GameSetupInfo(gp,mp); info.setMapFile(mapFile);
    GameInfo gi=GameStarter.Companion.startNewGame(info);
    TileMap tm=gi.getTileMap();
    geo.clear(); map=tm;
    {int minC=1000,maxC=-1000,minT=1000,maxT=-1000;
     for(Tile t:tm.getValues()){int c=HexMath.INSTANCE.getColumn(t.getPosition()),r=t.getPosition().getX()+t.getPosition().getY();minC=Math.min(minC,c);maxC=Math.max(maxC,c);minT=Math.min(minT,r);maxT=Math.max(maxT,r);}
     for(Tile t:tm.getValues()){int c=HexMath.INSTANCE.getColumn(t.getPosition()),r=t.getPosition().getX()+t.getPosition().getY();
       geo.put(t,new double[]{LON0+(LON1-LON0)*(c-minC)/(double)(maxC-minC),LAT0+(LAT1-LAT0)*(r-minT)/(double)(maxT-minT)});}}

    Civilization de=gi.getCivilization(G), su=gi.getCivilization(R);
    for(Civilization c:new Civilization[]{de,su}){
      for(MapUnit u:new ArrayList<>(toList(c.getUnits().getCivUnits()))) u.destroy(true);
      for(var tech:rules.getTechnologies().values()) if(tech.getColumn().getColumnNumber()<=13 && !c.getTech().isResearched(tech.getName())) c.getTech().addTechnology(tech.getName(),false);
    }
    Map<String,City> cities=new LinkedHashMap<>();
    for(Object[] d:CITIES){
      Civilization c=d[1].equals(G)?de:su; Tile t=near((double)d[2],(double)d[3]);
      City city=c.addCity(t.getPosition(),null); city.setName((String)d[0]); city.getPopulation().setPopulation(Math.max(3,(int)Math.round((int)d[4]*0.7))); cities.put((String)d[0],city);
    }
    // front line: every land tile near a city belongs to the side that held it in June 1941
    for(Tile t:geo.keySet()){
      if(t.isCityCenter())continue; String own=side(geo.get(t)[0],geo.get(t)[1]);
      City best=null;int bd=99; for(City c:cities.values()) if(c.getCiv().getCivID().equals(own)){int d=c.getCenterTile().aerialDistanceTo(t); if(d<bd){bd=d;best=c;}}
      City cur=t.getCity();
      if(best!=null&&bd<=(water(t)?2:7)) best.getExpansion().takeOwnership(t);
      else if(cur!=null) cur.getExpansion().relinquishOwnership(t);
    }
    // resources
    Object[][] res={{"Oil",26.0,45.2},{"Oil",25.2,44.9},{"Oil",15.5,51.6},{"Oil",12.5,51.2},{"Oil",40.2,45.0},{"Oil",45.3,44.0},{"Oil",44.0,45.0},{"Oil",46.5,53.8},
      {"Iron",18.6,50.4},{"Iron",14.8,48.0},{"Iron",33.4,48.0},{"Iron",42.5,54.5},{"Coal",18.0,50.3},{"Coal",13.0,51.0},{"Coal",38.5,48.5},{"Coal",37.0,54.0},
      {"Silk",16.0,49.0},{"Silver",14.0,50.0},{"Incense",22.5,45.5},{"Gems",17.0,48.5},{"Marble",12.5,49.0},{"Whales",17.0,55.0},{"Copper",23.0,46.5},{"Ivory",20.0,53.5},{"Dyes",19.5,47.0},{"Sugar",24.0,44.3},
      {"Silk",42.0,45.5},{"Silver",40.0,54.0},{"Incense",36.0,46.0},{"Gems",45.0,52.0},{"Marble",31.0,57.0},{"Copper",41.0,57.5},{"Ivory",33.0,60.8},{"Dyes",33.0,52.5},{"Sugar",29.0,52.0},{"Cotton",43.0,47.5},{"Spices",38.0,45.0},{"Pearls",28.0,44.0},{"Truffles",28.0,55.5},{"Citrus",44.0,44.0},{"Cocoa",46.0,56.0},
      {"Aluminum",18.0,47.2},{"Aluminum",17.5,46.8},{"Aluminum",33.5,59.0},{"Aluminum",43.0,57.0},
      {"Wheat",31.5,49.3},{"Wheat",33.5,49.5},{"Wheat",29.0,49.0},{"Wheat",34.0,47.3},{"Wheat",41.0,46.5},{"Wheat",21.0,46.8},{"Wheat",25.0,44.2},{"Wheat",17.5,52.4},
      {"Cattle",22.0,53.0},{"Cattle",36.0,57.0},{"Deer",35.0,58.0},{"Deer",40.0,58.5},{"Fish",19.0,55.5},{"Fish",31.5,44.8},{"Gold Ore",45.0,54.5},{"Wine",18.5,46.2},{"Furs",34.0,60.5},{"Salt",38.5,49.0}};
    for(Object[] r:res){Tile t=null;double bd=1e9; boolean wet=r[0].equals("Fish")||r[0].equals("Whales")||r[0].equals("Pearls");
      for(Tile o:geo.keySet()){ if(o.isCityCenter()||water(o)!=wet||bt(o).equals("Mountain")||o.getResource()!=null)continue; double d=Math.hypot((geo.get(o)[0]-(double)r[1])*.6,geo.get(o)[1]-(double)r[2]); if(d<bd){bd=d;t=o;}}
      String n=(String)r[0];
      if(!wet){t.removeTerrainFeature("Marsh"); if(!n.equals("Deer"))t.removeTerrainFeature("Forest"); else t.addTerrainFeature("Forest"); if(n.equals("Oil")||n.equals("Wheat")){t.removeTerrainFeature("Hill"); if(bt(t).equals("Tundra"))terrain(t,"Plains");} t.setTerrainTransients();}
      t.setTileResource(n,true); if(List.of("Oil","Iron","Coal","Aluminum").contains(n)) t.setResourceAmount(6);
      if(t.getOwner()!=null){String imp=n.equals("Oil")?"Oil well":n.equals("Wheat")?"Farm":n.equals("Cattle")?"Pasture":n.equals("Fish")||n.equals("Whales")||n.equals("Pearls")?"Fishing Boats":List.of("Wine","Silk","Sugar","Dyes","Cotton","Spices","Incense","Citrus","Cocoa").contains(n)?"Plantation":n.equals("Ivory")||n.equals("Truffles")?"Camp":n.equals("Marble")?"Quarry":n.equals("Deer")||n.equals("Furs")?"Camp":"Mine"; t.setImprovementBasic(imp);}
    }
    for(Tile t:geo.keySet()) if(t.getOwner()!=null&&!water(t)&&!t.isCityCenter()&&t.getResource()==null&&!bt(t).equals("Mountain")&&t.getImprovement()==null){
      List<String> f=t.getTerrainFeatures();
      if(f.contains("Hill")&&!f.contains("Forest")) t.setImprovementBasic("Mine");
      else if(f.isEmpty()&&(bt(t).equals("Grassland")||bt(t).equals("Plains"))) t.setImprovementBasic("Farm");
    }
    // transport network
    String[][] roads={{"Berlin","Breslau","Krakow"},{"Berlin","Konigsberg"},{"Berlin","Warsaw"},{"Breslau","Warsaw"},{"Berlin","Prague","Vienna","Budapest","Bucharest"},{"Vienna","Krakow","Warsaw","Konigsberg"}};
    String[][] soviet={{"Minsk","Smolensk","Moscow","Gorky"},{"Leningrad","Moscow","Voronezh","Kharkov","Kiev"},{"Voronezh","Stalingrad","Rostov","Stalino","Dnepropetrovsk","Kharkov"},{"Dnepropetrovsk","Sevastopol"}};
    String[][] sovroad={{"Riga","Vilnius","Minsk","Kiev","Lvov"},{"Riga","Leningrad"},{"Kiev","Odessa","Dnepropetrovsk"},{"Smolensk","Kiev"}};
    for(String[] l:roads)line(cities,l,RoadStatus.Road); for(String[] l:soviet)line(cities,l,RoadStatus.Road); line(cities,new String[]{"Smolensk","Moscow","Gorky"},RoadStatus.Railroad); for(String[] l:sovroad)line(cities,l,RoadStatus.Road);
    for(City c:cities.values()){
      int p=c.getPopulation().getPopulation();
      List<String> b=new ArrayList<>(List.of("Monument","Granary","Library","Market","Colosseum","Temple","Circus Maximus"));
      b.remove("Circus Maximus"); if(p>=6)b.addAll(List.of("Workshop","Barracks","Walls","Aqueduct")); if(p>=8)b.addAll(List.of("Factory","Castle","Bank","Theatre","Stadium")); if(p>=10)b.add("University");
      if(c.getCiv()==su){ b.removeAll(List.of("Castle","Workshop","Walls","University","Barracks")); if(!b.contains("Stadium")&&p>=5)b.add("Stadium"); if(p>=7&&!b.contains("Bank"))b.add("Bank"); }
      for(String n:b) if(rules.getBuildings().containsKey(n)&&!c.getCityConstructions().isBuilt(n)) c.getCityConstructions().addBuilding(n);
    }
    de.getDiplomacyFunctions().makeCivilizationsMeet(su,false);
    de.getDiplomacyManager(su).declareWar(new com.unciv.logic.civilization.diplomacy.DeclareWarReason(com.unciv.logic.civilization.diplomacy.WarType.DirectWar,null));

    // ----- Germany and allies -----
    army(de,"Panzer", 21.6,54.4, 22.3,53.8, 22.7,52.4, 22.8,52.0, 22.5,52.9, 22.6,51.3, 22.4,50.5, 21.8,50.2);
    army(de,"Infantry", 21.3,55.0, 21.9,54.9, 22.0,54.3, 21.0,54.0, 22.6,53.4, 22.0,52.8, 23.0,52.3, 23.1,51.8, 23.2,51.2, 22.9,50.6, 22.0,49.6, 21.5,52.0, 27.3,45.6, 27.8,46.3, 26.5,47.3, 24.5,60.9, 27.5,60.9, 21.0,49.8);
    army(de,"Artillery", 21.0,54.8, 21.8,52.6, 22.2,51.9, 21.6,51.0, 21.0,50.3, 26.8,45.6);
    army(de,"Anti-Tank Gun", 21.5,53.3, 22.0,51.5, 27.0,46.5);
    army(de,"Anti-Aircraft Gun", 13.4,52.5, 26.1,45.0);
    army(de,"Destroyer", 19.0,55.3, 18.0,55.6);
    army(de,"Worker", 20.0,52.5, 19.5,50.5, 21.0,54.5);
    army(de,"Great General", 22.0,52.3, 21.5,50.5);
    for(String n:new String[]{"Konigsberg","Warsaw","Krakow"}){air(cities.get(n),"Fighter",1);air(cities.get(n),"Bomber",2);}
    // ----- Soviet Union -----
    army(su,"Great War Infantry", 22.5,55.6, 23.3,54.9, 23.8,54.0, 24.2,53.1, 24.4,52.3, 24.5,51.4, 24.3,50.5, 23.6,49.3, 24.8,48.6, 27.5,48.2, 28.8,47.0, 29.2,45.9, 29.0,59.8, 29.8,60.8);
    army(su,"Infantry", 26.0,56.5, 27.0,54.5, 26.5,53.0, 27.0,51.0, 29.0,50.0, 29.5,47.5, 31.0,54.0, 33.0,55.8, 36.0,55.8, 37.0,54.8, 30.0,58.5);
    army(su,"Tank", 24.8,54.3, 25.5,52.8, 26.0,50.0, 36.5,55.2);
    army(su,"Artillery", 27.5,53.5, 30.0,50.8, 31.5,59.3, 36.8,56.2);
    army(su,"Anti-Tank Gun", 26.0,53.8, 29.5,50.2, 33.5,55.0);
    army(su,"Anti-Aircraft Gun", 37.6,55.75, 30.6,59.5);
    army(su,"Destroyer", 33.0,44.0);
    army(su,"Worker", 31.0,52.0, 36.0,52.5, 40.0,55.0);
    for(String n:new String[]{"Minsk","Kiev","Moscow"}){air(cities.get(n),"Fighter",1);air(cities.get(n),"Bomber",1);}

    de.addGold(1500); su.addGold(2500);
    for(City c:cities.values()) c.getCityConstructions().chooseNextConstruction();
    for(Tile t:geo.keySet()){t.setExplored(de,true,null);t.setExplored(su,true,null);}
    for(Civilization c:new Civilization[]{de,su}){c.getPopupAlerts().clear(); c.getNotifications().clear();}
    var cat=com.unciv.logic.civilization.Notification.NotificationCategory.War;
    de.addNotification("22 June 1941: Operation Barbarossa begins. You are at war with the Soviet Union.",cat,"OtherIcons/Pillage");
    de.addNotification("Goal: capture Moscow. Do not lose Berlin.",cat,"OtherIcons/Pillage");
    gi.setCurrentPlayer(G); gi.setCurrentPlayerCiv(de);
    { int t=0; while(t<1500){ gi.setTurns(t); if(gi.getYear(0)>=1941) break; t++; } System.out.println("turn="+gi.getTurns()+" year="+gi.getYear(0)); }
    for(Civilization c:gi.getCivilizations()) for(MapUnit u:toList(c.getUnits().getCivUnits())){u.updateVisibleTiles(true,null); u.setCurrentMovement((float)u.getMaxMovement(false));}
   
    for(Civilization c:new Civilization[]{de,su}){c.updateStatsForNextTurn(); System.out.println(c.getCivID()+" cities="+c.getCities().size()+" units="+toList(c.getUnits().getCivUnits()).size()+" happiness="+c.getHappiness()+" gold/turn="+c.getStats().getStatsForNextTurn().getGold()+" supply="+c.getStats().getUnitSupply()+" deficit="+c.getStats().getUnitSupplyDeficit()+" oil="+c.getCivResourcesByName().get("Oil")+" war="+c.isAtWarWith(c==de?su:de));}
    new java.io.File("out/scenarios").mkdirs();
    new FileHandle("out/scenarios/Operation Barbarossa").writeString(UncivFiles.Companion.gameInfoToString(gi,true,false),false,"UTF-8");
    StringBuilder sb=new StringBuilder();
    for(Tile t:geo.keySet()){MapUnit u=t.getMilitaryUnit(); sb.append(String.join(";",""+HexMath.INSTANCE.getColumn(t.getPosition()),""+(t.getPosition().getX()+t.getPosition().getY()),bt(t),String.join(",",t.getTerrainFeatures()),""+(t.getOwner()==null?"":t.getOwner().getCivID()),t.isCityCenter()?t.getCity().getName():"",u==null?"":u.getOwner()+":"+u.getName())).append("\n");}
    new FileHandle("out/tiles.csv").writeString(sb.toString(),false,"UTF-8");
    System.exit(0);
  }
  static <T> List<T> toList(kotlin.sequences.Sequence<T> s){List<T> l=new ArrayList<>();var i=s.iterator();while(i.hasNext())l.add(i.next());return l;}
  static void army(Civilization c,String unit,double... p){for(int i=0;i<p.length;i+=2){Tile t=near(p[i],p[i+1]);
      if(unit.equals("Destroyer")){ for(Tile o:geo.keySet()) if(water(o)&&Math.hypot((geo.get(o)[0]-p[i])*.6,geo.get(o)[1]-p[i+1])<.6&&o.getMilitaryUnit()==null){t=o;break;} }
      MapUnit u=c.getUnits().placeUnitNearTile(t.getPosition(),unit);
      if(u==null) System.out.println("FAILED "+unit+" "+p[i]+" "+p[i+1]);
      else if(!unit.equals("Destroyer")&&u.getTile().getOwner()!=null&&u.getTile().getOwner()!=c) System.out.println("WRONGSIDE "+c.getCivID()+" "+unit+" "+p[i]+" "+p[i+1]);}}
  static void air(City c,String unit,int n){for(int i=0;i<n;i++) if(c.getCiv().getUnits().placeUnitNearTile(c.getLocation(),unit)==null) System.out.println("FAILED air "+unit+" "+c.getName());}
  static void line(Map<String,City> m,String[] names,RoadStatus st){
    for(int i=0;i+1<names.length;i++){Tile a=m.get(names[i]).getCenterTile(),b=m.get(names[i+1]).getCenterTile();
      Map<Tile,Tile> prev=new HashMap<>();ArrayDeque<Tile> q=new ArrayDeque<>();q.add(a);prev.put(a,a);
      while(!q.isEmpty()){Tile t=q.poll(); if(t==b)break; var it=t.getNeighbors().iterator(); while(it.hasNext()){Tile o=it.next(); if(!prev.containsKey(o)&&!water(o)&&!bt(o).equals("Mountain")){prev.put(o,t);q.add(o);}}}
      if(!prev.containsKey(b)){System.out.println("no road "+names[i]+names[i+1]);continue;}
      for(Tile t=b;;t=prev.get(t)){t.setRoadStatus(st,t.getOwner()); if(t==a)break;}}}
}
