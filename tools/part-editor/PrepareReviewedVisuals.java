import com.google.gson.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.List;
import javax.imageio.ImageIO;

/** Export review artwork to an isolated staging tree. Never edits runtime resources or SQL. */
public final class PrepareReviewedVisuals {
    static final Gson JSON=new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    static Path output;
    static JsonArray files=new JsonArray(),parts=new JsonArray(),checks=new JsonArray();
    static JsonArray poses;
    static int n(JsonObject row,String key){return row.get(key).getAsInt();}
    static String sha(byte[] bytes)throws Exception{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));}
    static BufferedImage read(Path path)throws Exception {
        BufferedImage image=ImageIO.read(path.toFile());if(image==null)throw new IOException("Invalid PNG "+path);return image;
    }
    static BufferedImage scale(BufferedImage source,int w,int h) {
        BufferedImage image=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);Graphics2D g=image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(source,0,0,w,h,null);g.dispose();return image;
    }
    static Rectangle bounds(BufferedImage source) {
        int x0=source.getWidth(),y0=source.getHeight(),x1=-1,y1=-1;
        for(int y=0;y<source.getHeight();y++)for(int x=0;x<source.getWidth();x++)if((source.getRGB(x,y)>>>24)>32){
            x0=Math.min(x0,x);y0=Math.min(y0,y);x1=Math.max(x1,x);y1=Math.max(y1,y);
        }
        if(x1<0)throw new IllegalStateException("Empty frame");return new Rectangle(x0,y0,x1-x0+1,y1-y0+1);
    }
    static BufferedImage crop(BufferedImage source,Rectangle box) {
        BufferedImage image=new BufferedImage(box.width,box.height,BufferedImage.TYPE_INT_ARGB);
        for(int y=0;y<box.height;y++)for(int x=0;x<box.width;x++){
            int pixel=source.getRGB(box.x+x,box.y+y);image.setRGB(x,y,(pixel>>>24)<=8?0:pixel);
        }
        return image;
    }
    static BufferedImage[] cells(JsonObject row)throws Exception {
        BufferedImage source=read(Path.of(row.get("file").getAsString()));int cols=n(row,"cols"),rows=n(row,"rows");
        BufferedImage[] frames=new BufferedImage[cols*rows];Set<String> unique=new HashSet<>();int touching=0;
        for(int i=0;i<frames.length;i++){
            int col=i%cols,r=i/cols,x0=(int)Math.round(col*source.getWidth()/(double)cols),y0=(int)Math.round(r*source.getHeight()/(double)rows);
            int x1=(int)Math.round((col+1)*source.getWidth()/(double)cols),y1=(int)Math.round((r+1)*source.getHeight()/(double)rows);
            BufferedImage cell=source.getSubimage(x0,y0,x1-x0,y1-y0);Rectangle b=bounds(cell);
            if(b.x==0||b.y==0||b.x+b.width==cell.getWidth()||b.y+b.height==cell.getHeight())touching++;
            frames[i]=crop(cell,b);ByteArrayOutputStream raw=new ByteArrayOutputStream();ImageIO.write(frames[i],"png",raw);unique.add(sha(raw.toByteArray()));
        }
        if(frames.length>1&&unique.size()<2)throw new IllegalStateException("No articulated animation for "+row.get("item_id"));
        JsonObject check=new JsonObject();check.addProperty("item_id",n(row,"item_id"));check.addProperty("frames",frames.length);
        check.addProperty("distinct_source_frames",unique.size());check.addProperty("cells_touching_source_grid_edge",touching);
        check.addProperty("source_sha256",sha(Files.readAllBytes(Path.of(row.get("file").getAsString()))));checks.add(check);return frames;
    }
    static BufferedImage[] fit(BufferedImage[] cells,int w,int h,int maxW,int maxH,int bottom) {
        int bw=0,bh=0;for(BufferedImage cell:cells){bw=Math.max(bw,cell.getWidth());bh=Math.max(bh,cell.getHeight());}
        double factor=Math.min(maxW*4.0/bw,maxH*4.0/bh);BufferedImage[] result=new BufferedImage[cells.length];
        for(int i=0;i<cells.length;i++){
            BufferedImage sprite=scale(cells[i],Math.max(1,(int)Math.round(cells[i].getWidth()*factor)),Math.max(1,(int)Math.round(cells[i].getHeight()*factor)));
            BufferedImage frame=new BufferedImage(w*4,h*4,BufferedImage.TYPE_INT_ARGB);Graphics2D g=frame.createGraphics();
            g.drawImage(sprite,(frame.getWidth()-sprite.getWidth())/2,bottom*4-sprite.getHeight(),null);g.dispose();result[i]=frame;
        }
        return result;
    }
    static void save(String relative,BufferedImage image)throws Exception {
        Path path=output.resolve(relative);Files.createDirectories(path.getParent());ImageIO.write(image,"png",path.toFile());
        JsonObject f=new JsonObject();f.addProperty("path",relative);f.addProperty("sha256",sha(Files.readAllBytes(path)));
        f.addProperty("width",image.getWidth());f.addProperty("height",image.getHeight());files.add(f);
    }
    static void image(int id,BufferedImage master)throws Exception {
        if(id<1||id>=32767)throw new IllegalStateException("Image ID overflows client short");
        for(int z=1;z<=4;z++)save("Server/resources/normal/image/"+z+"/icon/"+id+".png",
                z==4?master:scale(master,Math.max(1,(int)Math.round(master.getWidth()*z/4.0)),Math.max(1,(int)Math.round(master.getHeight()*z/4.0))));
    }
    static BufferedImage icon(BufferedImage source) {
        return fit(new BufferedImage[]{crop(source,bounds(source))},24,24,22,22,23)[0];
    }
    static void part(int id,int type,int[][] data) {
        JsonObject row=new JsonObject();row.addProperty("id",id);row.addProperty("TYPE",type);row.addProperty("DATA",new Gson().toJson(data));parts.add(row);
    }
    static void costume(JsonObject row,BufferedImage[] cropped)throws Exception {
        if(!row.has("native_parts_file"))throw new IllegalStateException("Full-body-in-torso costume export is retired. Supply separate source-ordered parts.");
        BufferedImage atlas=read(Path.of(row.get("native_parts_file").getAsString()));
        JsonObject template=JsonParser.parseString(Files.readString(Path.of(row.get("native_template").getAsString()))).getAsJsonObject();
        int[][][] data={new int[3][3],new int[17][3],new int[14][3]};int next=0;BufferedImage portrait=null;
        JsonArray rig=new JsonArray();
        for(JsonElement e:template.getAsJsonArray("parts")){
            JsonObject p=e.getAsJsonObject();int slot=n(p,"slot"),index=n(p,"index"),source=n(p,"source_image");
            int dx=n(p,"dx"),dy=n(p,"dy");
            if(p.get("reserved").getAsBoolean()){data[slot][index]=new int[]{source,dx,dy};continue;}
            int cell=n(p,"cell"),col=cell%6,r=cell/6,x0=(int)Math.round(col*atlas.getWidth()/6.0),y0=(int)Math.round(r*atlas.getHeight()/7.0);
            int x1=(int)Math.round((col+1)*atlas.getWidth()/6.0),y1=(int)Math.round((r+1)*atlas.getHeight()/7.0);
            BufferedImage piece=atlas.getSubimage(x0,y0,x1-x0,y1-y0);piece=crop(piece,bounds(piece));
            BufferedImage reference=read(Path.of("Server/resources/normal/image/1/icon/"+source+".png"));
            int sourceW=reference.getWidth(),sourceH=reference.getHeight(),w=sourceW,h=sourceH;
            if(slot==0){w=(int)Math.round(sourceW*row.get("head_width_factor").getAsDouble());h=(int)Math.round(sourceH*row.get("head_height_factor").getAsDouble());dx+=(sourceW-w)/2;dy+=sourceH-h;}
            BufferedImage sprite=scale(piece,w*4,h*4);int imageId=row.getAsJsonArray("native_image_ids").get(next++).getAsInt();image(imageId,sprite);
            if(slot==0&&index==0)portrait=sprite;data[slot][index]=new int[]{imageId,dx,dy};
            if(dx<Byte.MIN_VALUE||dx>Byte.MAX_VALUE||dy<Byte.MIN_VALUE||dy>Byte.MAX_VALUE)throw new IllegalStateException("Native part offset overflow");
            JsonObject check=new JsonObject();check.addProperty("slot",slot);check.addProperty("frame",index);check.addProperty("source_image",source);
            check.addProperty("image",imageId);check.addProperty("width",w);check.addProperty("height",h);check.addProperty("dx",dx);check.addProperty("dy",dy);rig.add(check);
        }
        if(next!=31||portrait==null)throw new IllegalStateException("Incomplete native part atlas");
        for(int slot=0;slot<3;slot++)part(row.getAsJsonArray("parts").get(slot).getAsInt(),slot,data[slot]);
        image(n(row,"icon_id"),icon(portrait));
        Files.writeString(output.resolve("part-rig-"+n(row,"item_id")+".json"),JSON.toJson(rig)+"\n");
        JsonObject check=new JsonObject();check.addProperty("item_id",n(row,"item_id"));check.addProperty("separate_head_art",2);check.addProperty("separate_body_art",16);check.addProperty("separate_leg_art",13);check.addProperty("reserved_source_frames",3);
        check.addProperty("source_sha256",sha(Files.readAllBytes(Path.of(row.get("native_parts_file").getAsString()))));check.addProperty("full_body_in_body_layer",false);checks.add(check);
    }
    static void pet(JsonObject row,BufferedImage[] cropped)throws Exception {
        BufferedImage atlas;
        if(row.get("provenance").getAsString().startsWith("compatible_sourced")) {
            atlas=read(Path.of(row.get("file").getAsString()));if(atlas.getWidth()!=300||atlas.getHeight()!=2400)throw new IllegalStateException("Source pet frame contract changed");
            image(n(row,"icon_id"),read(Path.of(row.get("icon_file").getAsString())));
        }else{
            BufferedImage[] frames=fit(cropped,75,75,n(row,"sprite_limit_width"),n(row,"sprite_limit_height"),68);
            atlas=new BufferedImage(300,2400,BufferedImage.TYPE_INT_ARGB);Graphics2D g=atlas.createGraphics();for(int i=0;i<8;i++)g.drawImage(frames[i],0,i*300,null);g.dispose();
            image(n(row,"icon_id"),icon(cropped[0]));
        }
        image(n(row,"sprite_id"),atlas);
    }
    static void title(JsonObject row,BufferedImage[] cropped)throws Exception {
        int w=n(row,"logical_width"),h=n(row,"logical_height");BufferedImage atlas=fit(cropped,w,h,w,h,h)[0];
        if(row.get("provenance").getAsString().equals("exact_named_source_title"))atlas=read(Path.of(row.get("file").getAsString()));
        if(!row.has("keep_icon"))image(n(row,"icon_id"),icon(cropped[0]));
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();DataOutputStream d=new DataOutputStream(bytes);
        d.writeByte(1);d.writeByte(0);d.writeByte(0);d.writeByte(0);d.writeByte(w);d.writeByte(h);
        d.writeShort(1);d.writeByte(1);d.writeShort(-w/2);d.writeShort(-71-h+19);d.writeByte(0);d.writeShort(4);for(int i=0;i<4;i++)d.writeShort(0);d.close();
        for(int z=1;z<=4;z++){
            save("Server/Eff/effect/x"+z+"/img/ImgEffect_"+n(row,"effect_id")+".png",z==4?atlas:scale(atlas,w*z,h*z));
            String relative="Server/Eff/effect/x"+z+"/data/DataEffect_"+n(row,"effect_id");Path path=output.resolve(relative);Files.createDirectories(path.getParent());Files.write(path,bytes.toByteArray());
            JsonObject f=new JsonObject();f.addProperty("path",relative);f.addProperty("sha256",sha(bytes.toByteArray()));files.add(f);
        }
    }
    static void review(JsonArray rows,String kind,String filename)throws Exception {
        List<JsonObject> selected=new ArrayList<>();for(JsonElement e:rows){JsonObject r=e.getAsJsonObject();String k=r.get("kind").getAsString();if(kind.equals("costumes")?k.equals("costume"):kind.equals("pets")?(k.equals("pet")||k.equals("back")):(k.equals("icon")||k.equals("title")))selected.add(r);}
        if(selected.isEmpty())return;
        int cols=3,cw=440,ch=250;BufferedImage sheet=new BufferedImage(cols*cw,((selected.size()+cols-1)/cols)*ch,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=sheet.createGraphics();g.setColor(new Color(26,30,36));g.fillRect(0,0,sheet.getWidth(),sheet.getHeight());
        for(int i=0;i<selected.size();i++){
            JsonObject r=selected.get(i);int x=i%cols*cw,y=i/cols*ch;g.setColor(new Color(39,44,52));g.fillRect(x+3,y+3,cw-6,ch-6);g.setColor(Color.WHITE);g.setFont(new Font("Segoe UI",Font.BOLD,17));g.drawString("#"+n(r,"item_id")+" "+r.get("name").getAsString(),x+12,y+27);
            g.setFont(new Font("Segoe UI",0,13));String provenance=r.get("provenance").getAsString();g.drawString(provenance.startsWith("new_")?"MAU MOI / cho duyet":provenance.startsWith("compatible_")?"ANH NGUON CUNG CHU DE / "+r.get("source_name").getAsString():"ANH NGUON KHOP TEN",x+12,y+47);
            BufferedImage[] c=r.has("native_parts_file")?new BufferedImage[]{nativeComposite(r,0),nativeComposite(r,2),nativeComposite(r,9),nativeComposite(r,11)}:cells(r);int[] samples=c.length==16?new int[]{0,6,9,11}:c.length==8?new int[]{0,2,5,7}:c.length==4?new int[]{0,1,2,3}:new int[]{0};
            for(int j=0;j<samples.length;j++){
                BufferedImage frame=c[samples[j]];double factor=Math.min((cw/(double)samples.length-10)/frame.getWidth(),175.0/frame.getHeight());int w=(int)Math.round(frame.getWidth()*factor),h=(int)Math.round(frame.getHeight()*factor);
                g.drawImage(frame,x+(int)((j+.5)*cw/samples.length)-w/2,y+65+(175-h)/2,w,h,null);
            }
        }
        g.dispose();Path path=output.resolve(filename);ImageIO.write(sheet,"png",path.toFile());
    }
    static BufferedImage nativeComposite(JsonObject row,int pose)throws Exception {
        BufferedImage canvas=new BufferedImage(256,288,BufferedImage.TYPE_INT_ARGB);Graphics2D g=canvas.createGraphics();
        for(int slot:new int[]{0,2,1}){
            int id=row.getAsJsonArray("parts").get(slot).getAsInt();JsonObject part=null;for(JsonElement e:parts)if(n(e.getAsJsonObject(),"id")==id)part=e.getAsJsonObject();
            JsonArray info=poses.get(pose).getAsJsonArray().get(slot==1?2:slot==2?1:0).getAsJsonArray();
            JsonArray frame=JsonParser.parseString(part.get("DATA").getAsString()).getAsJsonArray().get(info.get(0).getAsInt()).getAsJsonArray();
            Path path=output.resolve("Server/resources/normal/image/4/icon/"+frame.get(0).getAsInt()+".png");if(!Files.exists(path))path=Path.of("Server/resources/normal/image/4/icon/"+frame.get(0).getAsInt()+".png");
            g.drawImage(read(path),128+(info.get(1).getAsInt()+frame.get(1).getAsInt())*4,228+(-info.get(2).getAsInt()+frame.get(2).getAsInt())*4,null);
        }
        g.dispose();return crop(canvas,bounds(canvas));
    }
    static void composeAllNativePoses(JsonArray rows)throws Exception {
        Map<Integer,JsonObject> byId=new HashMap<>();for(JsonElement e:parts){JsonObject p=e.getAsJsonObject();byId.put(n(p,"id"),p);}
        int composed=0;JsonArray failures=new JsonArray();
        for(JsonElement e:rows){JsonObject row=e.getAsJsonObject();if(!row.get("kind").getAsString().equals("costume"))continue;
            int cw=240,ch=280,cols=8,count=poses.size()*2;BufferedImage sheet=new BufferedImage(cw*cols,((count+cols-1)/cols)*ch,BufferedImage.TYPE_INT_RGB);
            Graphics2D g=sheet.createGraphics();g.setColor(new Color(28,32,39));g.fillRect(0,0,sheet.getWidth(),sheet.getHeight());
            for(int p=0;p<poses.size();p++)for(int side=0;side<2;side++){
                int index=p*2+side,x=index%cols*cw,y=index/cols*ch,dir=side==0?1:-1,cx=x+cw/2,cy=y+228;
                g.setColor(new Color(46,50,58));g.drawLine(x+10,cy,x+cw-10,cy);g.setColor(Color.WHITE);g.setFont(new Font("Segoe UI",0,13));g.drawString("#"+n(row,"item_id")+" pose "+p+" / "+(dir==1?"RIGHT":"LEFT"),x+7,y+19);
                for(int slot:new int[]{0,2,1}){
                    int infoIndex=slot==1?2:slot==2?1:0;JsonArray info=poses.get(p).getAsJsonArray().get(infoIndex).getAsJsonArray();
                    int id=row.getAsJsonArray("parts").get(slot).getAsInt();JsonArray frame=JsonParser.parseString(byId.get(id).get("DATA").getAsString()).getAsJsonArray().get(info.get(0).getAsInt()).getAsJsonArray();
                    int imageId=frame.get(0).getAsInt();Path path=output.resolve("Server/resources/normal/image/4/icon/"+imageId+".png");
                    if(!Files.exists(path))path=Path.of("Server/resources/normal/image/4/icon/"+imageId+".png");BufferedImage image=read(path);
                    int px=cx+(info.get(1).getAsInt()+frame.get(1).getAsInt())*4*dir,py=cy+(-info.get(2).getAsInt()+frame.get(2).getAsInt())*4;
                    Rectangle ink=boundsOrNull(image);if(ink!=null){int left=dir==1?px+ink.x:px-ink.x-ink.width,right=left+ink.width;
                        if(left<x||right>x+cw||py+ink.y<y+25||py+ink.y+ink.height>y+ch){JsonObject error=new JsonObject();error.addProperty("item",n(row,"item_id"));error.addProperty("pose",p);error.addProperty("direction",dir);failures.add(error);}
                    }
                    g.drawImage(image,dir==1?px:px,py,dir==1?image.getWidth():-image.getWidth(),image.getHeight(),null);
                }
                composed++;
            }
            g.dispose();ImageIO.write(sheet,"png",output.resolve("composed-costume-"+n(row,"item_id")+".png").toFile());
        }
        JsonObject result=new JsonObject();result.addProperty("composed_part_poses",composed);result.addProperty("native_client_run",false);
        result.addProperty("scope","Composite using native CharInfo indices, offsets and both mirror anchors; actual client validation still required after review.");result.add("clipped_composites",failures);
        Files.writeString(output.resolve("composed-pose-check.json"),JSON.toJson(result)+"\n");
    }
    static Rectangle boundsOrNull(BufferedImage image){try{return bounds(image);}catch(IllegalStateException empty){return null;}}
    public static void main(String[] args)throws Exception {
        JsonObject plan=JsonParser.parseString(Files.readString(Path.of(args[0]))).getAsJsonObject();output=Path.of(args[1]);Files.createDirectories(output);
        poses=JsonParser.parseString(Files.readString(Path.of("tools/part-editor/char-info.json"))).getAsJsonObject().getAsJsonArray("frames");
        JsonArray rows=plan.getAsJsonArray("items");for(JsonElement entry:rows){JsonObject row=entry.getAsJsonObject();BufferedImage[] c=row.has("native_parts_file")?null:cells(row);switch(row.get("kind").getAsString()){
            case "costume" -> costume(row,c);
            case "pet" -> pet(row,c);
            case "back" -> {BufferedImage[] f=fit(c,n(row,"logical_width"),n(row,"logical_height"),n(row,"sprite_limit_width"),n(row,"sprite_limit_height"),48);for(int i=0;i<f.length;i++)image(row.getAsJsonArray("frame_ids").get(i).getAsInt(),f[i]);image(n(row,"icon_id"),icon(c[0]));}
            case "icon" -> image(n(row,"icon_id"),icon(c[0]));
            case "title" -> title(row,c);
            default -> throw new IllegalStateException("Unknown asset kind");
        }}
        review(rows,"costumes","review-costumes.png");review(rows,"pets","review-pets.png");review(rows,"other","review-icons-titles.png");composeAllNativePoses(rows);
        JsonObject result=new JsonObject();result.addProperty("status","prepared_only_pending_user_review");result.addProperty("runtime_installed",false);
        result.add("items",rows);result.add("parts",parts);result.add("files",files);result.add("frame_checks",checks);
        Files.writeString(output.resolve("prepared-manifest.json"),JSON.toJson(result)+"\n");System.out.println("Staged "+rows.size()+" items, "+parts.size()+" parts and "+files.size()+" files. Runtime untouched.");
    }
}
