import com.unciv.UncivGame;
import com.unciv.logic.*;
import com.unciv.logic.civilization.*;
import com.unciv.logic.city.City;
import com.unciv.logic.files.UncivFiles;
import com.unciv.logic.map.mapunit.MapUnit;
import com.unciv.logic.map.tile.Tile;
import com.unciv.logic.battle.*;
import com.unciv.models.metadata.GameSettings;
import com.unciv.models.ruleset.RulesetCache;
import com.badlogic.gdx.files.FileHandle;
import java.util.*;
// Checks the special rules one by one. Usage: java Mechanics <scenario file>
public class Mechanics {
  static <T> List<T> list(kotlin.sequences.Sequence<T> s){List<T> l=new ArrayList<>();var i=s.iterator();while(i.hasNext())l.add(i.next());return l;}
  static City city(Civilization c,String part){for(City x:c.getCities())if(x.getName().contains(part))return x;throw new RuntimeException(part);}
  static List<String> buildable(GameInfo gi,City x){var l=new ArrayList<String>();for(var u:gi.getRuleset().getUnits().values())if(u.isBuildable(x.getCityConstructions()))l.add(u.getName());return l;}
  static String strength(Civilization c,MapUnit u,MapUnit foe){
    var m=BattleDamage.INSTANCE.getAttackModifiers(new MapUnitCombatant(u),new MapUnitCombatant(foe),u.getTile());
    var l=new ArrayList<String>(); for(var e:m.entrySet()) if(e.getKey().toString().contains("Veteran")) l.add(e.getKey()+" "+e.getValue()+"%"); return l.toString();}
  public static void main(String[] a){
    UncivGame game=new UncivGame(true); UncivGame.Companion.setCurrent(game);
    GameSettings s=new GameSettings(); s.setShowTutorials(false); game.setSettings(s);
    RulesetCache.INSTANCE.loadRulesets(true,false);
    GameInfo gi=UncivFiles.Companion.gameInfoFromString(new FileHandle(a[0]).readString("UTF-8")); game.setGameInfo(gi);
    Civilization de=gi.getCivilization("Germany"), su=gi.getCivilization("Russia");
    for(Civilization c:new Civilization[]{de,su}){ c.updateStatsForNextTurn(); var st=c.getStats().getStatsForNextTurn();
      System.out.println(c.getCivID()+" happiness="+c.getHappiness()+" supplyDeficit="+c.getStats().getUnitSupplyDeficit()+" science="+st.getScience()+" culture="+st.getCulture()+" gold="+st.getGold()+" ammo="+c.getResourceAmount("Ammunition")+" policyCost="+c.getPolicies().getCultureNeededForNextPolicy()+" techCost(Sloped)="+c.getTech().costOfTech("Sloped Armour")); }
    System.out.println("station "+buildable(gi,city(de,"Station"))+"  tankworks "+buildable(gi,city(de,"Tank Works")));
    // strength of districts, defaults, oil, war factory
    int low=999,high=0,fort=999; int gold=0,others=0; for(Civilization c:new Civilization[]{de,su}) for(City x:c.getCities()){ int v=new CityCombatant(x).getDefendingStrength(null); low=Math.min(low,v);high=Math.max(high,v);
      if(x.getCityConstructions().isBuilt("Fortress District")) fort=Math.min(fort,v);
      var q=x.getCityConstructions(); if(!(q.isBuilt("Barracks District")||q.isBuilt("Tank Works")||q.isBuilt("Aircraft Works")||q.isBuilt("Arsenal")||q.isBuilt("Shipyard"))){others++; if(x.getCityConstructions().currentConstructionName().equals("Gold"))gold++;} }
    System.out.println("strength weakest="+low+" weakest fortress="+fort+" strongest="+high+"; non-producing on Gold="+gold+"/"+others);
    System.out.println("oil stock de="+de.getResourceAmount("Oil")+" su="+su.getResourceAmount("Oil"));
    var wf=gi.getRuleset().getBuildings().get("War Factory");
    System.out.println("War Factory in tank works="+wf.isBuildable(city(de,"Tank Works").getCityConstructions())+" in airfield="+wf.isBuildable(city(de,"Airfield").getCityConstructions()));
    var pzu=gi.getRuleset().getUnits().get("Panzer"); System.out.println("panzer costs "+pzu.getStockpiledResourceRequirements(city(de,"Tank Works").getState()));
    var pol=gi.getRuleset().getPolicies(); de.getPolicies().addCulture(5000);
    System.out.println("before: mass="+de.getPolicies().isAdoptable(pol.get("Mass Assault"),true)+" fire="+de.getPolicies().isAdoptable(pol.get("Superior Firepower"),true));
    de.getPolicies().adopt(pol.get("Mobile Warfare"),false);
    System.out.println("after Mobile Warfare: mass="+de.getPolicies().isAdoptable(pol.get("Mass Assault"),true)+" fire="+de.getPolicies().isAdoptable(pol.get("Superior Firepower"),true)+" spearheads="+de.getPolicies().isAdoptable(pol.get("Spearheads"),true));
    // artillery: find one, give it a target, fire, then empty the stockpile
    MapUnit art=null; for(MapUnit u:list(de.getUnits().getCivUnits())) if(u.getName().equals("Artillery")){art=u;break;}
    Tile target=null; for(Tile t:list(art.getTile().getTilesInDistance(2))) if(t.aerialDistanceTo(art.getTile())==2&&!t.isWater()&&!t.isImpassible()&&t.getMilitaryUnit()==null&&!t.isCityCenter()){target=t;break;}
    for(Tile t:list(art.getTile().getTilesInDistance(3))) if(t.getMilitaryUnit()!=null&&t.getMilitaryUnit().getCiv()==su) t.getMilitaryUnit().destroy(true);
    MapUnit foe=su.getUnits().placeUnitNearTile(target.getPosition(),"Infantry");
    int before=de.getResourceAmount("Ammunition"); float c0=de.getPolicies().getStoredCulture(); foe.setHealth(5);
    Battle.INSTANCE.attack(new MapUnitCombatant(art),new MapUnitCombatant(foe));
    System.out.println("shot: enemy health="+foe.getHealth()+" ammo "+before+" -> "+de.getResourceAmount("Ammunition")+" culture gained="+(de.getPolicies().getStoredCulture()-c0));
    de.gainStockpiledResource(gi.getRuleset().getTileResources().get("Ammunition"),-de.getResourceAmount("Ammunition"));
    art.setAttacksThisTurn(0); art.setCurrentMovement(2f);
    System.out.println("empty stock: can attack="+!art.hasUnique(com.unciv.models.ruleset.unique.UniqueType.CannotAttack, art.getCache().getState(), false));
    // research and upgrade
    for(String t:new String[]{"Sloped Armour","Heavy Howitzers"}) de.getTech().addTechnology(t,false);
    System.out.println("after research: tankworks "+buildable(gi,city(de,"Tank Works"))+" arsenal "+buildable(gi,city(de,"Arsenal")));
    MapUnit pz=null; for(MapUnit u:list(de.getUnits().getCivUnits())) if(u.getName().equals("Panzer")){pz=u;break;}
    System.out.println("panzer upgradesTo="+pz.getBaseUnit().getUpgradesTo()+" germany gets="+de.getEquivalentUnit(pz.getBaseUnit().getUpgradesTo()).getName());
    // medical truck beside a wounded unit
    MapUnit med=null; for(MapUnit u:list(de.getUnits().getCivUnits())) if(u.getName().equals("Medical Truck")){med=u;break;}
    MapUnit hurt=null; for(Tile t:list(med.getTile().getNeighbors())) if(!t.isWater()&&!t.isImpassible()&&t.getMilitaryUnit()==null&&!t.isCityCenter()){hurt=de.getUnits().placeUnitNearTile(t.getPosition(),"Infantry");break;}
    hurt.setHealth(50); int with=hurt.getHealAmountForCurrentTile(); med.destroy(true); System.out.println("heal with truck="+with+" without="+hurt.getHealAmountForCurrentTile()+" adjacentTruck="+hurt.getTile().aerialDistanceTo(med.getTile()));
    // promotions
    int promoted=0,total=0; for(MapUnit u:list(de.getUnits().getCivUnits())){ if(!u.isMilitary())continue; total++; if(!u.getPromotions().getPromotions().isEmpty())promoted++; }
    System.out.println("German military units with promotions: "+promoted+"/"+total);
    for(String n:new String[]{"Infantry","Panzer","Artillery","Fighter","Bomber","Submarine"}) for(MapUnit u:list(de.getUnits().getCivUnits())) if(u.getName().equals(n)){
      var av=new TreeSet<String>(); for(var p:gi.getRuleset().getUnitPromotions().values()) if(p.getUnitTypes().contains(u.getBaseUnit().getUnitType())) av.add(p.getName().replaceAll(" I+$",""));
      System.out.println(n+" has "+u.getPromotions().getPromotions()+" can specialize in "+av); break; }
    // field marshal aura and repeatable research
    int marshals=0; MapUnit fm=null; for(MapUnit u:list(de.getUnits().getCivUnits())) if(u.getName().equals("Field Marshal")){marshals++;fm=u;}
    System.out.println("field marshals="+marshals+" e.g. "+fm.getInstanceName()+"; generals="+list(de.getUnits().getCivUnits()).stream().filter(u->u.getName().equals("Great General")).count());
    MapUnit inf=null; for(MapUnit u:list(de.getUnits().getCivUnits())) if(u.getName().equals("Infantry")&&u.getTile().aerialDistanceTo(fm.getTile())>2&&u.getTile().aerialDistanceTo(fm.getTile())<=7){inf=u;break;}
    MapUnit enemy=null; for(MapUnit u:list(su.getUnits().getCivUnits())) if(u.isMilitary()&&!u.getName().equals("Fighter")&&!u.getName().equals("Bomber")){enemy=u;break;}
    var bonus=GreatGeneralImplementation.INSTANCE.getGreatGeneralBonus(new MapUnitCombatant(inf),new MapUnitCombatant(enemy),CombatAction.Attack);
    System.out.println("aura at distance "+inf.getTile().aerialDistanceTo(fm.getTile())+": "+bonus.getFirst()+" "+bonus.getSecond()+"%");
    System.out.println("Veteran Cadres available before the 5 techs="+de.getTech().canBeResearched("Veteran Cadres"));
    for(String t:new String[]{"Assault Weapons","Aero Engines","High Velocity Guns","Half-Tracks"}) de.getTech().addTechnology(t,false);
    for(int i=0;i<3;i++){ de.getTech().addTechnology("Veteran Cadres",false); System.out.println("level "+(i+1)+": "+strength(de,inf,enemy)+" again="+de.getTech().canBeResearched("Veteran Cadres")); }
    String saved=UncivFiles.Companion.gameInfoToString(gi,true,false);
    GameInfo again=UncivFiles.Companion.gameInfoFromString(saved); Civilization de2=again.getCivilization("Germany");
    MapUnit inf2=list(de2.getUnits().getCivUnits()).stream().filter(u->u.getName().equals("Infantry")).findFirst().get();
    MapUnit en2=list(again.getCivilization("Russia").getUnits().getCivUnits()).stream().filter(u->u.isMilitary()).findFirst().get();
    System.out.println("after save+load: "+strength(de2,inf2,en2));
    System.exit(0);
  }
}
