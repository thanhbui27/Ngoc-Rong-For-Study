import com.google.gson.*;
import java.lang.reflect.*;
import java.nio.file.*;
import java.util.*;
import nro.models.Part;
import nro.models.PartManager;
import nro.models.item.*;
import nro.models.player.Player;
import nro.models.player.PetFollow;
import nro.manager.MiniPetManager;
import nro.manager.PetFollowManager;
import nro.server.Manager;
import nro.services.InventoryService;

/** Exercise real BE equipment validation in memory; never starts the server or connects to a DB. */
public final class ExhaustiveVisualEquipmentCheck {
    static JsonObject lower(JsonObject row) {
        JsonObject result = new JsonObject();
        row.entrySet().forEach(e -> result.add(e.getKey().toLowerCase(Locale.ROOT), e.getValue()));
        return result;
    }
    static int number(JsonObject r, String key) { return r.get(key).getAsInt(); }
    static JsonArray rows(JsonObject data, String table) {
        JsonArray out = new JsonArray();
        data.getAsJsonArray(table).forEach(r -> out.add(lower(r.getAsJsonObject())));
        return out;
    }
    static int slot(int type) {
        return switch(type) { case 11,17 -> 8; case 23,24 -> 9; case 72 -> 10;
            case 18,21 -> 11; case 39 -> 12; case 32 -> 6; case 35 -> 7; default -> type; };
    }
    public static void main(String[] args) throws Exception {
        Gson gson = new GsonBuilder().setPrettyPrinting().create();
        JsonObject data = JsonParser.parseString(Files.readString(Path.of(args[0]))).getAsJsonObject();
        JsonObject plan = JsonParser.parseString(Files.readString(Path.of(args[1]))).getAsJsonObject();
        // Bypass only Manager's server/DB bootstrap. The tested equipment methods stay real.
        Field unsafeField = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        unsafeField.setAccessible(true);
        sun.misc.Unsafe unsafe = (sun.misc.Unsafe) unsafeField.get(null);
        Field instance = Manager.class.getDeclaredField("i"); instance.setAccessible(true);
        instance.set(null, unsafe.allocateInstance(Manager.class));
        for (JsonElement e : rows(data,"part")) {
            JsonObject r=e.getAsJsonObject(); Part part=new Part();
            part.setId((short)number(r,"id")); part.setType((byte)number(r,"type"));
            part.setPartData(gson.fromJson(r.get("data").getAsString(),int[][].class));
            PartManager.getInstance().add(part);
        }
        for(JsonElement e:rows(data,"cai_trang")) {
            JsonObject r=e.getAsJsonObject(); Manager.CAI_TRANGS.add(new CaiTrang(number(r,"id_temp"),
                number(r,"head"),number(r,"body"),number(r,"leg"),number(r,"bag")));
        }
        for(JsonElement e:rows(data,"img_by_name")) {
            JsonObject r=e.getAsJsonObject(); Manager.IMAGES_BY_NAME.put(r.get("name").getAsString(),(byte)number(r,"n_frame"));
        }
        for(JsonElement e:rows(data,"flag_bag")) {
            JsonObject r=e.getAsJsonObject(); FlagBag f=new FlagBag();f.id=number(r,"id");
            String[] ids=r.get("icon_data").getAsString().split(",");f.iconEffect=new short[ids.length];
            for(int n=0;n<ids.length;n++)f.iconEffect[n]=Short.parseShort(ids[n].trim()); Manager.FLAGS_BAGS.add(f);
        }
        Set<Integer> readyMini=new HashSet<>();
        for(JsonElement e:plan.getAsJsonArray("items")) {
            JsonObject r=e.getAsJsonObject();if(r.get("ready").getAsBoolean()&&r.get("category").getAsString().equals("mini_pets")) readyMini.add(number(r,"id"));
        }
        for(JsonElement e:rows(data,"mini_pet")) {
            JsonObject r=e.getAsJsonObject();if(readyMini.contains(number(r,"id_temp"))) MiniPetManager.gI().add(new MinipetTemplate(number(r,"id_temp"),(short)number(r,"head"),(short)number(r,"body"),(short)number(r,"leg")));
        }
        Method validPet=PetFollowManager.class.getDeclaredMethod("hasValidSprite",PetFollow.class);validPet.setAccessible(true);
        for(JsonElement e:rows(data,"pet_follow")) {
            JsonObject r=e.getAsJsonObject();PetFollow pet=new PetFollow(number(r,"id_temp"),number(r,"icon"),number(r,"width"),number(r,"height"),(byte)number(r,"frame"));
            if((boolean)validPet.invoke(null,pet))PetFollowManager.gI().add(pet);
        }
        Method equip=InventoryService.class.getDeclaredMethod("putItemBody",Player.class,Item.class);equip.setAccessible(true);
        Method usesMini=InventoryService.class.getDeclaredMethod("usesMiniPet",ItemTemplate.class);usesMini.setAccessible(true);
        Manager.ITEM_OPTION_TEMPLATES.addAll(java.util.stream.IntStream.range(0,256).mapToObj(n -> new ItemOptionTemplate(n,"test",0)).toList());
        Player actor=new Player();actor.nPoint.power=Long.MAX_VALUE;
        JsonArray results=new JsonArray();int attempts=0,failures=0;
        for(JsonElement e:plan.getAsJsonArray("items")) {
            JsonObject r=e.getAsJsonObject();ItemTemplate t=new ItemTemplate();
            t.id=(short)number(r,"id");t.type=(byte)number(r,"type");t.part=(short)number(r,"part");
            t.gender=(byte)number(r,"gender");t.name=r.get("name").getAsString();
            boolean expectedReady=r.get("ready").getAsBoolean();JsonObject result=new JsonObject();result.addProperty("id",t.id);
            JsonArray errors=new JsonArray();int checks=0;
            for(byte gender=0;gender<3;gender++) {
                actor.gender=gender;actor.head=0;actor.inventory.itemsBody.clear();for(int n=0;n<13;n++)actor.inventory.itemsBody.add(new Item());
                Item item=new Item();item.template=t;item.quantity=1;
                boolean callerReady=t.type==72?PetFollowManager.gI().findByID(t.id)!=null:
                    (t.type==18||t.type==21)?(boolean)usesMini.invoke(null,t):true;
                Item returned=callerReady?(Item)equip.invoke(InventoryService.gI(),actor,item):item;
                boolean accepted=returned!=item;
                boolean expected=expectedReady&&(t.gender==3||t.gender==gender);
                if(accepted!=expected)errors.add("gender="+gender+" accepted="+accepted+" expected="+expected);
                if(accepted&&(slot(t.type)<0||actor.inventory.itemsBody.get(slot(t.type))!=item))errors.add("wrong equipment slot");
                if(accepted&&t.type==5) {
                    int[] resolved=CostumeAppearance.forPlayer(actor,t);JsonArray slots=r.getAsJsonArray("slots");
                    for(int n=0;n<3;n++)if(slots.get(n).getAsInt()>=0&&(resolved==null||resolved[n]!=slots.get(n).getAsInt()))errors.add("wrong resolved costume slot "+n);
                }
                if (accepted) {
                    int[] actual = {actor.getHead(), actor.getBody(), actor.getLeg()};
                    for (int k=0;k<3;k++) {
                        Part visual = PartManager.getInstance().find(actual[k]);
                        if (visual==null||visual.getType()!=k)errors.add("equipped appearance has wrong part type at slot "+k);
                    }
                } else if (t.type==0 || t.type==1 || t.type==5) {
                    // Simulate a previously saved bad item: login/display must stay safe too.
                    actor.inventory.itemsBody.set(slot(t.type),item);
                    int[] actual={actor.getHead(),actor.getBody(),actor.getLeg()};
                    for(int k=0;k<3;k++){Part visual=PartManager.getInstance().find(actual[k]);if(visual==null||visual.getType()!=k)errors.add("saved rejected item corrupts visible slot "+k);}
                }
                checks++;attempts++;
            }
            result.addProperty("passed",errors.size()==0);result.addProperty("equipAttempts",checks);result.add("errors",errors);
            if(errors.size()>0)failures++;results.add(result);
        }
        JsonObject report=new JsonObject();report.addProperty("passed",failures==0);report.addProperty("items",results.size());report.addProperty("equipAttempts",attempts);report.addProperty("failures",failures);report.addProperty("databaseWrites",0);report.add("results",results);
        Files.writeString(Path.of(args[2]),gson.toJson(report));
        System.out.println("Items="+results.size()+" equipAttempts="+attempts+" failures="+failures+" databaseWrites=0");
        System.exit(failures==0?0:1);
    }
}
