package obro1961.chatpatches.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import obro1961.chatpatches.translate.*;
import obro1961.chatpatches.tts.EngineCaps;
import java.util.ArrayList;
import java.util.List;
import java.util.function.*;
import java.time.Duration;

import static obro1961.chatpatches.gui.SettingsDraft.blank;

/** A native screen shared by the chat gear and Mod Menu. All measurements are GUI pixels. */
public final class StudySettingsScreen extends Screen {
    private static final int BG=0xFF131C29, PANEL=0xFF1D2A3B, LINE=0xFF31435A, HOVER=0xFF344C63,
            TEXT=0xFFF0F5FC, DIM=0xFFADBED1, MINT=0xFF78E4C2, INK=0xFF10282A, BLUE=0xFFA6CCFF, WARN=0xFFFFC47A;
    private enum Page { TRANSLATE, READ, SERVICES, CHAT, RULES, GLOSSARY, AUDIO, HISTORY, SEARCH, LOOK, MENU, POSITION, PROVIDER, HEALTH, LANGUAGE, OPTIONS, MODELS, THINKING, AUTH, DETAIL, EDIT }
    private static final String[] TABS={"tab.translate","tab.tts","s.services","s.chat"};
    private final Screen parent;
    private final SettingsDraft d = new SettingsDraft();
    private Page page=Page.TRANSLATE;
    private int tab, left, top, w, h, x, y, span, step, first, capacity, returnRow;
    private ApiProvider editing;
    private boolean voices, library = true, speechModels;
    private Subscriptions.Entry selected;
    private SubscriptionEditor form;
    private int modelRequest;
    private ModelCatalog.Result catalog;
    private String warning="";
    private String query="", languageTitle="", initialCode="";
    private boolean allowAuto, centerChoice, refreshSearch;
    private Consumer<String> pick;
    private EditBox search;
    private int caret;
    private final List<IntConsumer> rows = new ArrayList<>();
    private final List<Consumer<GuiGraphics>> art = new ArrayList<>();
    private List<GlossaryPack.PackInfo> packs;

    public static Screen build(Screen parent) { return new StudySettingsScreen(parent); }
    private StudySettingsScreen(Screen parent) { super(Component.literal("ChatPatches")); this.parent=parent; }
    private static Component label(String key) {
        if (key.startsWith("=")) return Component.literal(key.substring(1));
        if (key.startsWith("text.")) return Component.translatable(key);
        return Component.translatable("chatstudy.ui."+(key.contains(".")?key:"opt."+key));
    }
    private static String tr(String key) { return label(key).getString(); }
    private static String nz(String s) { return s==null?"":s; }
    private void change() { if (form == null) d.dirty=true; else form.dirty=true; warning=""; }
    private void go(Page target) {
        if (page.ordinal()<4 && target.ordinal()>=4) returnRow=first;
        first=0;
        if (target.ordinal()<4) tab=target.ordinal();
        page=target;
        warning="";
        rebuildWidgets();
    }
    private void back() {
        if(page==Page.MODELS){ modelRequest++; go(Page.EDIT); return; }
        if(page==Page.EDIT){ cancelEdit(); return; }
        if(page==Page.THINKING || page==Page.AUTH){go(Page.OPTIONS);return;}
        if(page==Page.OPTIONS){go(Page.EDIT);return;}
        if(page==Page.HEALTH){go(Page.RULES);return;}
        page=Page.values()[tab]; first=returnRow; warning=""; rebuildWidgets();
    }
    @Override public void onClose() {
        if (page.ordinal()>=4) { back(); return; }
        cancel();
    }
    private void cancel() {
        if (d.dirty) {
            minecraft.setScreen(new net.minecraft.client.gui.screens.ConfirmScreen(
                    discard -> minecraft.setScreen(discard?parent:this),label("s.discard"),label("s.discardHint"),label("s.drop"),label("s.keep")));
        } else minecraft.setScreen(parent);
    }
    private void save() {
        for (var group : List.of(d.translations,d.voices)) for (var p : group) {
            boolean speech = group == d.voices;
            boolean online = Subscriptions.online(p, speech);
            String error = d.needsNewKey(p) ? "s.replaceKey" : null;
            if (error == null && online && p.enabled && d.touched(p)) {
                if (!ApiEndpoint.valid(p.baseUrl)) error = "s.badUrl";
                else if (blank(speech ? p.ttsModel : p.model)) error = "s.noModelName";
                else if (!ready(p,speech)) error = "s.noKey";
            }
            if (error != null) {
                editing=p; voices=speech; tab=2; library=online;
                if (online) {
                    selected = Subscriptions.entries(d.t, d.r).stream().filter(item -> item.contains(p)).findFirst().orElseThrow();
                    edit(selected);
                } else go(Page.PROVIDER);
                warning=tr(error); return;
            }
        }
        try { new java.text.SimpleDateFormat(d.display.timeDate); }
        catch(IllegalArgumentException ex) {tab=3;go(Page.LOOK);warning=tr("s.badTime");return;}
        if (d.dirty) {
            try { d.save(); }
            catch (java.io.UncheckedIOException ex) { go(Page.TRANSLATE); warning=tr("s.writeFail"); return; }
        }
        minecraft.setScreen(parent);
    }
    private String fit(String s,int max) {
        if (max<=0) return "";
        if (font.width(s)<=max) return s;
        return font.plainSubstrByWidth(s,Math.max(0,max-font.width("...")))+"...";
    }
    private void text(GuiGraphics g,String value,int x,int y,int max,int color) {
        g.drawString(font,fit(value,max),x,y,color,false);
    }
    private void centered(GuiGraphics g,String value,int x,int y,int width,int color) {
        String t=fit(value,width-6); text(g,t,x+(width-font.width(t))/2,y,width,color);
    }
    private static void box(GuiGraphics g,int x,int y,int w,int h,int color) {
        g.fill(x+1,y,x+w-1,y+h,color); g.fill(x,y+1,x+1,y+h-1,color); g.fill(x+w-1,y+1,x+w,y+h-1,color);
    }
    private static void icon(GuiGraphics g,int x,int y,int color,String... pixels) {
        for (int i=0;i<pixels.length;i++) for(int j=0;j<pixels[i].length();j++)
            if(pixels[i].charAt(j)=='#') g.fill(x+j,y+i,x+j+1,y+i+1,color);
    }
    private void glyph(GuiGraphics g,int x,int y,int n,int c) {
        switch(n) {
            case 0 -> icon(g,x,y,c,"......#..",".......#.","#########",".......#.","..#...#..",".#.......","#########",".#.......","..#......");
            case 1 -> icon(g,x,y,c,"....#....","...##..#.","..###...#","#####.#.#","#####.#.#","#####.#.#","..###...#","...##..#.","....#....");
            case 2 -> icon(g,x,y,c,"#########","#.#.....#","#########",".........","#########","#.#.....#","#########","....#....","..#####..");
            case 3 -> icon(g,x,y,c,".#######.","#.......#","#.......#","#.#.#.#.#","#.......#","#.......#",".##..###.","..#.#....","..##.....");
        }
    }
    @FunctionalInterface private interface Paint { void draw(GuiGraphics g,boolean hover); }
    private Button button(int bx,int by,int bw,int bh,Component name,Runnable action,Paint paint) {
        var b=new Button(bx,by,bw,bh,name,ignored->action.run(),(message)->message.get()) {
            @Override protected void renderContents(GuiGraphics g,int mx,int my,float delta) {
                paint.draw(g,isHoveredOrFocused());
                if(isFocused() && minecraft.getLastInputType().isKeyboard()) g.renderOutline(bx,by,bw,bh,TEXT);
            }
        };
        return addRenderableWidget(b);
    }
    private Button pill(int bx,int by,int bw,int bh,String key,boolean accent,Runnable action) {
        return button(bx,by,bw,bh,label(key),action,(g,hover)->{
            box(g,bx,by,bw,bh,accent?(hover?0xFFAAFFE2:MINT):(hover?HOVER:LINE));
            centered(g,tr(key),bx,by+(bh-8)/2,bw,accent?INK:TEXT);
        });
    }
    private void tip(AbstractWidget b,Component message) {
        b.setTooltip(Tooltip.create(message)); b.setTooltipDelay(Duration.ofMillis(460));
    }
    private void mark(GuiGraphics g,int right,int cy,boolean on) {
        int sx=right-21;
        box(g,sx,cy-5,21,10,on?MINT:0xFF52667E);
        g.fill(sx+(on?12:2),cy-3,sx+(on?19:9),cy+3,on?INK:TEXT);
    }
    private void toggle(int bx,int by,int bw,int bh,String key,BooleanSupplier value,Consumer<Boolean> set,String help) {
        var b=button(bx,by,bw,bh,label(key),()->{ set.accept(!value.getAsBoolean());change(); },(g,hover)->{
            boolean on=value.getAsBoolean();
            box(g,bx,by,bw,bh,hover?HOVER:PANEL);
            text(g,tr(key),bx+7,by+(bh-8)/2,bw-43,TEXT);
            mark(g,bx+bw-7,by+bh/2,on);
        });
        if (help!=null) tip(b,label(help));
        else if(font.width(tr(key))>bw-43) tip(b,label(key));
    }
    private void toggle(String key,BooleanSupplier value,Consumer<Boolean> set) {
        rows.add(ry->toggle(x,ry,span,step-2,key,value,set,null));
    }
    private void duo(String a,BooleanSupplier av,Consumer<Boolean> as,String b,BooleanSupplier bv,Consumer<Boolean> bs) {
        if(Math.max(font.width(tr(a)),font.width(tr(b)))+43>(span-4)/2){toggle(a,av,as);toggle(b,bv,bs);return;}
        rows.add(ry->{int half=(span-4)/2;
            toggle(x,ry,half,step-2,a,av,as,null);toggle(x+half+4,ry,span-half-4,step-2,b,bv,bs,null);
        });
    }
    private void link(String key,String hint,Runnable action) {
        rows.add(ry->{int bh=step-2;
            var b=button(x,ry,span,bh,label(key),action,(g,hover)->{
                box(g,x,ry,span,bh,hover?HOVER:PANEL);
                int ty=ry+(bh-8)/2;
                text(g,tr(key),x+7,ty,span-28,TEXT);
                if (hint!=null && font.width(tr(key))+font.width(hint)+38<span) text(g,hint,x+span-23-font.width(hint),ty,span-32,DIM);
                text(g,">",x+span-13,ty,10,MINT);
            });
            if(font.width(tr(key))>span-28)tip(b,label(key));
        });
    }
    private void note(String value,int color) {
        rows.add(ry->art.add(g->text(g,value,x+5,ry+(step-10)/2,span-10,color)));
    }
    private void page(String key,Page page) {link(key,null,()->go(page));}
    private void number(String key,IntSupplier get,IntConsumer set,int min,int max,int unit,String suffix) {
        rows.add(ry->{
            int bh=step-2,bw=Math.min(126,span/2),start=x+span-bw;
            art.add(g->{box(g,x,ry,span,bh,PANEL);text(g,tr(key),x+7,ry+(bh-8)/2,span-bw-13,TEXT);
            });
            var slider=new AbstractSliderButton(start+23,ry,bw-46,bh,label(key),
                    Math.clamp((get.getAsInt()-min)/(double)(max-min),0,1)) {
                @Override protected void updateMessage() {setMessage(label(key).copy().append(" "+get.getAsInt()+suffix));}
                @Override protected void applyValue() {
                    int n=Math.clamp(min+Math.round(value*(max-min)/unit)*unit,min,max);
                    if(n!=get.getAsInt()){set.accept(n);change();}
                }
                @Override public void renderWidget(GuiGraphics g,int mx,int my,float delta) {
                    value=Math.clamp((get.getAsInt()-min)/(double)(max-min),0,1);
                    int bx=getX(),bw=getWidth(),sy=getY()+bh-4;
                    if(isHoveredOrFocused())box(g,bx,ry,bw,bh,HOVER);
                    centered(g,get.getAsInt()+suffix,bx,ry+(bh-10)/2,bw,MINT);
                    g.fill(bx+4,sy,bx+bw-4,sy+1,LINE);
                    int mark=bx+4+(int)Math.round((bw-9)*value);
                    g.fill(bx+4,sy,mark,sy+1,MINT);g.fill(mark-1,sy-1,mark+2,sy+2,MINT);
                }
            };
            slider.updateMessage();
            addRenderableWidget(slider);
            tip(slider,label(key));
            for (int sign:new int[]{-1,1}) {
                int pos=sign<0?start:x+span-22;
                var b=pill(pos,ry,22,bh,sign<0?"=-":"=+",false,()->{set.accept(Math.clamp((long)get.getAsInt()+sign*unit,min,max));slider.updateMessage();change();});
                tip(b,label(key));
            }
        });
    }
    // Preserve the original padding, cursor and hit testing while drawing our own frame.
    private EditBox input(int bx,int by,int bw,int bh,String key,boolean secret) {
        var edit=new EditBox(font,bx,by,bw,bh,label(key)) {
            @Override public boolean isBordered() {return false;}
            @Override public int getInnerWidth() {return getWidth()-8;}
            @Override protected net.minecraft.network.chat.MutableComponent createNarrationMessage() {
                return secret?label(key).copy():super.createNarrationMessage();
            }
            @Override public void renderWidget(GuiGraphics g,int mx,int my,float delta) {
                box(g,bx,by,bw,bh,isFocused()?MINT:isHovered()?BLUE:LINE);
                box(g,bx+1,by+1,bw-2,bh-2,0xFF142232);
                super.renderWidget(g,mx,my,delta);
            }
        };
        edit.setTextColor(TEXT);edit.setTextShadow(false);
        return edit;
    }
    private void field(String key,String value,Consumer<String> set,String hint,boolean secret) {
        rows.add(ry->{
            int bh=step-2,tw=Math.min(span/3,Math.max(64,font.width(tr(key))+14));
            String initial=nz(value);
            var edit=input(x+tw,ry,span-tw,bh,key,secret);
            edit.setMaxLength(Math.max(4096,initial.length()));
            if (secret) edit.addFormatter((s,i)->net.minecraft.util.FormattedCharSequence.forward("*".repeat(s.length()),net.minecraft.network.chat.Style.EMPTY));
            edit.setValue(initial); edit.moveCursorToStart(false);
            edit.setResponder(v->{set.accept(v);change();});
            if (hint!=null) edit.setHint(Component.literal(hint).withStyle(net.minecraft.ChatFormatting.GRAY));
            art.add(g->{box(g,x,ry,span,bh,PANEL);text(g,tr(key),x+7,ry+(bh-8)/2,tw-10,TEXT);});
            addRenderableWidget(edit);
        });
    }
    private void direction(boolean incoming) {
        var t=d.t;
        String tag=incoming?"s.in":"s.out";
        rows.add(ry->toggle(x,ry,span,step-2,tag,()->incoming?t.autoEnabled&&!t.translateOnClick:t.translateOutgoing,
                v->{if(incoming){t.autoEnabled=v;t.translateOnClick=false;}else t.translateOutgoing=v;},incoming?"s.inHelp":"s.outHelp"));
        rows.add(ry->{
            int half=(span-24)/2;
            language(x,ry,half,incoming?"inSource":"outSource",incoming?t.sourceLanguage:t.outgoingSourceLanguage,incoming,
                    v->{if(incoming)t.sourceLanguage=v;else t.outgoingSourceLanguage=v;});
            language(x+half+24,ry,span-half-24,incoming?"inTarget":"outTarget",incoming?t.targetLanguage:t.outgoingTargetLanguage,false,
                    v->{if(incoming)t.targetLanguage=v;else t.outgoingTargetLanguage=v;});
            art.add(g->icon(g,x+half+7,ry+(step-9)/2,MINT,"......#..",".......#.","........#","##########","........#",".......#.","......#.."));
        });
    }
    private void language(int bx,int by,int bw,String key,String raw,boolean auto,Consumer<String> set) {
        String value=MinecraftLanguageCatalog.displayComponent(raw).getString();
        String locale=LanguageRegistry.preferredLocale(raw);
        String code=locale==null?"":displayCode(locale);
        int bh=step-2;
        Component name=label(key).copy().append("  "+value+"  "+code);
        var b=button(bx,by,bw,bh,name,()->{
            languageTitle=key;allowAuto=auto;query="";centerChoice=true;
            initialCode=locale==null?"auto":locale;
            pick=v->{if(!java.util.Objects.equals(raw,v)){set.accept(v);change();}back();};
            go(Page.LANGUAGE);
        },(g,hover)->{
            box(g,bx,by,bw,bh,hover?HOVER:0xFF24374C);
            int ty=by+(bh-8)/2;
            boolean showCode=!code.isEmpty() && font.width(value)+font.width(code)+35<=bw;
            text(g,value,bx+8,ty,bw-24,BLUE);
            if(showCode) text(g,code,bx+bw-21-font.width(code),ty,bw-23,DIM);
            icon(g,bx+bw-13,ty+2,DIM,"#...#",".#.#.","..#..");
        });
        tip(b,name);
    }
    private static String displayCode(String locale) {
        int i=locale.indexOf('_');
        if(i<0)return locale;
        return locale.substring(0,i)+"-"+locale.substring(i+1).toUpperCase(java.util.Locale.ROOT);
    }
    private void languageRows() {
        String needle=query.trim().toLowerCase(java.util.Locale.ROOT).replace('-', '_');
        if(allowAuto && (needle.isEmpty() || "auto".contains(needle) || tr("lang.auto").toLowerCase(java.util.Locale.ROOT).contains(needle))) {
            choice(tr("lang.auto"),"auto");
        }
        for (var entry:MinecraftLanguageCatalog.entries()) {
            var lang=LanguageRegistry.fromLocale(entry.code());
            if(lang==null || LanguageRegistry.isUnsupportedLocale(entry.code()))continue;
            String hay=entry.label()+" "+entry.nativeName()+" "+entry.code()+" "+lang.nameZh+" "+lang.promptName+" "+lang.id;
            if(!hay.toLowerCase(java.util.Locale.ROOT).replace('-', '_').contains(needle))continue;
            choice(entry.label(),entry.code());
        }
        if(rows.isEmpty())note(tr("s.empty"),DIM);
        centerChoice=false;
    }
    private void choice(String name,String code) {
        boolean selected=code.equalsIgnoreCase(initialCode);
        if(selected&&centerChoice)first=Math.max(0,rows.size()-capacity/2);
        rows.add(ry->{
            int bh=step-2;
            var b=button(x,ry,span,bh,Component.literal(name+"   "+code),()->pick.accept(code.equals("auto")?"自动检测":code),(g,hover)->{
                box(g,x,ry,span,bh,hover?HOVER:selected?0xFF213E46:PANEL);
                if(selected)icon(g,x+6,ry+(bh-6)/2,MINT,".......#","......#.",".....#..","#...#...",".#.#....","..#.....");
                int ty=ry+(bh-8)/2;
                text(g,name,x+20,ty,span-36-font.width(code),selected?MINT:TEXT);
                text(g,code,x+span-8-font.width(code),ty,font.width(code),DIM);
            });
            if(font.width(name)+font.width(code)+36>span)tip(b,b.getMessage());
        });
    }
    @Override public void tick() {
        if(refreshSearch){
            refreshSearch=false;
            if(page==Page.LANGUAGE || page==Page.MODELS){
                caret=search.getCursorPosition();first=0;rebuildWidgets();
                setFocused(search);search.moveCursorTo(Math.min(caret,query.length()),false);
            }
        }
    }
    @Override protected void setInitialFocus(){
        if((page==Page.LANGUAGE || page==Page.MODELS) && search!=null)setInitialFocus(search);else super.setInitialFocus();
    }
    private void content() {
        var t=d.t;var r=d.r;var c=d.display;var history=d.history;
        switch(page){
            case TRANSLATE -> {
                direction(true); direction(false);
                toggle("outgoingPreview",()->t.outgoingPreview,v->t.outgoingPreview=v);
                link("s.rules",tr("s.rulesHint"),()->go(Page.RULES));
                link("s.glossary",tr("s.packs"),()->go(Page.GLOSSARY));
            }
            case RULES -> {
                toggle("translateOwn",()->t.translateOwnMessages,v->t.translateOwnMessages=v);
                toggle("translateSystem",()->t.translateSystemMessages,v->t.translateSystemMessages=v);
                toggle("syncGameLanguage",()->"sync_mc".equals(t.languageSyncMode),v->t.languageSyncMode=v?"sync_mc":"off");
                field("outgoingCommands",t.channelCommands==null?"":String.join(", ",t.channelCommands),v->t.channelCommands=splitCommandPatterns(v),"msg *, tell *, w *",false);
                number("timeout",()->t.timeoutMs,v->t.timeoutMs=v,1000,60000,500," ms");
                page("group.rateLimitHealth",Page.HEALTH);
            }
            case GLOSSARY -> {
                link("openGlossaryFolder",null,()->net.minecraft.util.Util.getPlatform().openPath(Glossary.dir()));
                link("reloadGlossary",null,()->{Glossary.load();packs=null;rebuildWidgets();});
                if(packs==null) packs=Glossary.listPacks();
                for(var pack:packs){String fn=pack.fileName();
                    toggle("="+fn+"  ("+pack.entryCount()+")",()->!t.disabledGlossaries.contains(fn),v->{
                        t.disabledGlossaries.remove(fn); if(!v)t.disabledGlossaries.add(fn);
                    });
                }
            }
            case HEALTH -> {
                number("backoffBase",()->t.rateLimitBackoffMs,v->t.rateLimitBackoffMs=v,1000,60000,1000," ms");
                number("backoffCap",()->t.rateLimitBackoffMaxMs,v->t.rateLimitBackoffMaxMs=v,30000,300000,5000," ms");
                link("resetCircuitBreakers",null,()->{TranslationManager.resetCircuitBreakers();rebuildWidgets();});
                for (var p:ConfigStore.translate().providers) if(p!=null && p.enabled){
                    String id=String.valueOf(p.slot);
                    String state=TranslationManager.isCoolingDown(id)?"s.cool":TranslationManager.isCircuitOpen(id)?"s.pause":"s.noPause";
                    note("#"+id+"   "+providerName(p)+"    /    "+tr(state),state.equals("s.noPause")?DIM:WARN);
                }
            }
            case READ -> {
                duo("readOriginal",()->r.readOriginal,v->r.readOriginal=v,"readTranslation",()->r.readTranslation,v->r.readTranslation=v);
                duo("readOwnFull",()->r.speakOwnMessages,v->r.speakOwnMessages=v,"readSystem",()->r.speakSystemMessages,v->r.speakSystemMessages=v);
                number("volumeFull",()->Math.round(100*r.volume),v->r.volume=v/100f,0,100,5,"%");
                number("s.wait",()->r.maxQueueSeconds,v->r.maxQueueSeconds=v,0,60,1," s");
                link("s.voices",tr("s.configure"),()->{library=false;voices=true;go(Page.SERVICES);});
                page("s.audio",Page.AUDIO);
                note(tr("s.waitHelp"),DIM);
            }
            case AUDIO -> {
                number("minLength",()->r.minLength,v->r.minLength=v,1,50,1,"");
                number("maxLength",()->r.maxLength,v->r.maxLength=v,50,1000,10,"");
                number("timeout",()->r.timeoutMs,v->r.timeoutMs=v,5000,60000,1000," ms");
                number("cacheSize",()->r.cacheSize,v->r.cacheSize=v,0,256,8,"");
            }
            case SERVICES -> services();
            case DETAIL -> details();
            case EDIT -> subscriptionFields(editing);
            case MODELS -> modelRows();
            case OPTIONS -> subscriptionOptions(editing);
            case AUTH -> {
                link("=Authorization", "Bearer", () -> auth("", null, null));
                link("=api-key", "Azure", () -> auth("api-key", "", null));
                link("=x-api-key", null, () -> auth("x-api-key", "", null));
                link("s.noAuth", null, () -> auth("", null, "none"));
                note(tr("s.authHelp"), DIM);
            }
            case THINKING -> {
                for (ThinkingMode mode : ThinkingMode.values()) {
                    if (mode == ThinkingMode.CUSTOM && !ThinkingMode.hasCustom(editing)) continue;
                    link(thinkingLabel(mode), mode == ThinkingMode.of(editing) ? tr("s.selected") : null, () -> {
                        change();
                        editing.thinkingMode = mode;
                        back();
                    });
                }
                note(tr("s.autoHelp"), DIM);
                note(tr("s.modeHelp"), DIM);
            }
            case PROVIDER -> providerFields(editing);
            case LANGUAGE -> languageRows();
            case CHAT -> {
                page("group.chatAppearance",Page.LOOK);page("group.contextMenu",Page.MENU);
                page("group.chatSearch",Page.SEARCH);page("group.chatHistory",Page.HISTORY);
                page("text.chatpatches.group.buttonPosition",Page.POSITION);
            }
            case MENU -> {
                toggle("enableMenu",()->c.contextMenu,v->c.contextMenu=v);
                toggle("deleteWarn",()->c.contextDeletionWarning,v->c.contextDeletionWarning=v);
                toggle("deleteSound",()->c.contextDeletionSizzle,v->c.contextDeletionSizzle=v);
                field("replyFormat",c.contextReplyFormat,v->c.contextReplyFormat=v,"/msg $ ",false);
            }
            case LOOK -> {
                toggle("timestamp",()->c.time,v->c.time=v);
                field("timeFormat",c.timeDate,v->c.timeDate=v,"HH:mm:ss",false);
                duo("counter",()->c.counter,v->c.counter=v,"showNameFull",()->c.name,v->c.name=v);
                number("chatWidth",()->c.chatWidth,v->c.chatWidth=v,0,600,10,"");
                number("chatHeight",()->c.chatHeight,v->c.chatHeight=v,0,600,10,"");
                number("maxMessages",()->c.chatMaxMessages,v->c.chatMaxMessages=v,0,32767,50,"");
            }
            case HISTORY -> {
                number("historyLoadLimit",()->history.restoreLimit,v->history.restoreLimit=v,100,10000,100,"");
                number("historyLoadDays",()->history.restoreDays,v->history.restoreDays=v,1,30,1,"");
                toggle("historyLoadOnce",()->history.restoreOncePerLaunch,v->history.restoreOncePerLaunch=v);
                var boundary=history.historyBoundary;
                toggle("historyBoundary",()->boundary.enabled,v->boundary.enabled=v);
                field("boundaryStart",boundary.startFormat,v->boundary.startFormat=v,"{date}",false);
                field("boundaryEnd",boundary.endText,v->boundary.endText=v,"",false);
            }
            case SEARCH -> {
                toggle("enableSearch",()->c.search,v->c.search=v);
                toggle("caseSensitive",()->c.caseSensitive,v->c.caseSensitive=v);
                toggle("regexSearch",()->c.regex,v->c.regex=v);
                toggle("emptySearchAll",()->c.searchEmptyShowsFullChat,v->c.searchEmptyShowsFullChat=v);
            }
            case POSITION -> {
                number("text.chatpatches.gearOffsetX",()->c.gearOffsetX,v->c.gearOffsetX=v,-240,240,1,"");
                number("text.chatpatches.gearOffsetY",()->c.gearOffsetY,v->c.gearOffsetY=v,-240,240,1,"");
                link("s.restore",null,()->{c.gearOffsetX=0;c.gearOffsetY=0;change();});
                note(tr("s.offset"),DIM);
            }
        }
    }
    private void switchService(boolean saved, boolean speech) {
        library=saved; voices=speech; first=0; warning=""; rebuildWidgets();
    }

    private void edit(Subscriptions.Entry item) {
        form = new SubscriptionEditor(item);
        editing = form.chat;
        go(Page.EDIT);
    }

    private void endEdit(boolean stored) {
        form = null;
        editing = null;
        page = Page.SERVICES;
        if (stored) library = true;
        first = returnRow;
        warning = "";
        rebuildWidgets();
    }

    private void cancelEdit() {
        if (!form.dirty) { endEdit(false); return; }
        minecraft.setScreen(new net.minecraft.client.gui.screens.ConfirmScreen(discard -> {
            if (discard) endEdit(false);
            minecraft.setScreen(this);
        },label("s.discard"),label("s.discardForm"),label("s.drop"),label("s.keep")));
    }

    private void saveEdit() {
        String error = form.error();
        if (error != null) { go(Page.EDIT); warning=tr(error); return; }
        var next = form.finish(d);
        try { d.commit(form.before, next); }
        catch (java.io.UncheckedIOException failure) { warning=tr("s.writeFail"); return; }
        selected = next;
        returnRow = Math.max(0, savedEntries().indexOf(next)+1-capacity/2);
        endEdit(true);
    }

    private void deleteEntry() {
        minecraft.setScreen(new net.minecraft.client.gui.screens.ConfirmScreen(ok -> {
            if (ok) try {
                d.commit(selected, new Subscriptions.Entry(null,null));
                selected = null;
                endEdit(true);
            } catch (java.io.UncheckedIOException failure) { warning=tr("s.writeFail"); }
            minecraft.setScreen(this);
        }, label("s.removeConfirm"), Component.literal(entryName(selected)), label("s.remove"), label("s.cancel")));
    }

    private List<Subscriptions.Entry> savedEntries() {
        var list = Subscriptions.entries(d.t,d.r);
        list.removeIf(item -> {
            var p = item.owner();
            return !p.subscription && !p.enabled && blank(p.baseUrl) && blank(p.apiKey)
                    && blank(p.model) && blank(p.ttsModel) && p.connectionId == null;
        });
        return list;
    }

    private String entryName(Subscriptions.Entry item) {
        var p = item.owner();
        String title = "在线朗读（OpenAI 兼容）".equals(p.title) ? tr("s.cloudVoice")
                : !blank(p.title) ? p.title : ApiEndpoint.host(p.baseUrl);
        if (blank(title)) title = tr("s.subscription");
        return title + (item.chat()==null ? "  V#" : "  #") + p.slot;
    }

    private void services() {
        var list = savedEntries();
        link("s.add", tr("s.compatible"), () -> edit(new Subscriptions.Entry(null,null)));
        if (library) {
            if (list.isEmpty()) {
                note(tr("s.emptyLibrary"), TEXT);
                note(tr("s.newHint"), DIM);
            }
            for (var item : list) savedRow(item, true);
            if (!list.isEmpty()) note(tr("s.priorityHint"), DIM);
            return;
        }
        for (var item : list) if ((voices ? item.speech() : item.chat()) != null) savedRow(item, false);
        if(!voices) toggle("enableFreeApi",()->d.t.freeApiEnabled,v->d.t.freeApiEnabled=v);
        for (ApiProvider p : voices ? d.voices : d.translations) if (!subscription(p)) service(p);
    }

    private boolean preferred(ApiProvider p, boolean speech) {
        return p != null && p.enabled && Integer.toString(p.slot).equals(speech ? d.r.activeProvider : d.t.activeProvider);
    }

    private void pickService(Subscriptions.Entry item, boolean speech) {
        var p = speech ? item.speech() : item.chat();
        if (p == null || blank(speech ? p.ttsModel : p.model)) { edit(item); return; }
        if (preferred(p,speech)) { selected=item; go(Page.DETAIL); return; }
        boolean previous = p.enabled;
        p.enabled = true;
        if (!p.implemented || !ready(p,speech)) {
            p.enabled = previous;
            edit(item);
            warning = tr("s.missing");
            return;
        }
        if (speech) d.r.activeProvider = Integer.toString(p.slot);
        else d.t.activeProvider = Integer.toString(p.slot);
        d.touch(p);
        rebuildWidgets();
    }

    private void quick(Subscriptions.Entry item, boolean speech, int bx, int ry, int bw) {
        var p = speech ? item.speech() : item.chat();
        String model = p == null ? "" : nz(speech ? p.ttsModel : p.model);
        boolean current = preferred(p, speech);
        boolean backup = p != null && p.enabled && !current;
        String key = speech ? (blank(model)?"s.addVoice":current?"s.voiceFirst":"s.useVoice")
                            : (blank(model)?"s.addChat":current?"s.chatFirst":"s.useChat");
        if (backup && !blank(model)) key = speech ? "s.voiceBackup" : "s.chatBackup";
        if (!speech && backup && Integer.toString(p.slot).equals(d.t.outgoingProvider)) key = "s.outFirst";
        var b = pill(bx,ry,bw,step-2,key,current,()->pickService(item,speech));
        tip(b, Component.literal((blank(model)?tr("s.edit"):model) + "  ·  " + tr(backup?"s.promote":"s.priorityHint")));
    }

    private void savedRow(Subscriptions.Entry item, boolean both) {
        String title = entryName(item);
        String suffix = (item.chat()==null ? "  V#" : "  #") + item.owner().slot;
        String name = title.substring(0,title.length()-suffix.length());
        String chat = item.chat()==null ? "" : nz(item.chat().model);
        String speech = item.speech()==null ? "" : nz(item.speech().ttsModel);
        String models = both ? (chat.isEmpty()?speech:speech.isEmpty()?chat:chat+" / "+speech) : voices?speech:chat;
        rows.add(ry -> {
            int bw = Math.min(span/4,Math.max(58, font.width(tr("s.voiceFirst"))+12));
            int width = span-(bw+3)*(both?2:1), bh=step-2;
            var b=button(x,ry,width,bh,Component.literal(title),()->{selected=item;go(Page.DETAIL);},(g,hover)->{
                boolean active = ((both || !voices) && item.chat()!=null && item.chat().enabled)
                        || ((both || voices) && item.speech()!=null && item.speech().enabled);
                box(g,x,ry,width,bh,hover?HOVER:PANEL);
                int ty=ry+(bh-8)/2;
                int line = both ? ty-5 : ty;
                g.fill(x+6,line+2,x+10,line+6,active?MINT:DIM);
                int nameWidth = both ? width-32 : width/2;
                String shortName = fit(name, nameWidth-font.width(suffix));
                text(g,shortName,x+16,line,nameWidth,TEXT);
                text(g,suffix,x+16+font.width(shortName),line,font.width(suffix),active?MINT:BLUE);
                if (both) text(g,models.isEmpty()?tr("s.noModels"):models,x+16,line+10,width-32,DIM);
                else text(g,models,x+23+nameWidth,ty,width-nameWidth-38,DIM);
                text(g,">",x+width-11,ty,9,BLUE);
            });
            tip(b,Component.literal(title+"   "+models+"   ·   "+tr("s.manage")));
            if(both) quick(item,false,x+width+3,ry,bw);
            quick(item,both || voices,x+span-bw,ry,bw);
        });
    }

    private void details() {
        ApiProvider chat=selected.chat(), speech=selected.speech();
        link("s.edit", ApiEndpoint.host(selected.owner().baseUrl), () -> edit(selected));
        if (chat != null) {
            toggle("="+tr("s.chatSwitch")+"   "+nz(chat.model), ()->chat.enabled, v->{d.touch(chat); chat.enabled=v;});
            prefer("s.preferIn", chat, ()->d.t.activeProvider, v->d.t.activeProvider=v);
            prefer("s.preferOut", chat, ()->d.t.outgoingProvider, v->d.t.outgoingProvider=v);
        }
        if (speech != null) {
            toggle("="+tr("s.voiceSwitch")+"   "+nz(speech.ttsModel), ()->speech.enabled, v->{d.touch(speech); speech.enabled=v;});
            prefer("s.preferVoice", speech, ()->d.r.activeProvider, v->d.r.activeProvider=v);
        }
        if (selected.removable()) link("s.remove", null, this::deleteEntry);
        if (rows.size()<7) note(tr("s.preferHelp"), DIM);
    }

    private boolean subscription(ApiProvider p) {
        return Subscriptions.online(p, voices);
    }

    private String providerName(ApiProvider p) {
        if (subscription(p)) {
            if (!blank(p.title) && !p.title.equals(p.name) && !p.title.equals("在线朗读（OpenAI 兼容）")) return p.title;
            if (p.subscription || blank(p.name)) return tr("s.subscription");
            if ("deepseek".equalsIgnoreCase(p.name)) return tr("group.online");
        }
        if (!blank(p.title) && TranslationManager.looksFree(p) && !p.title.startsWith("免费") && !p.title.equals(p.name)) return p.title;
        return switch(nz(p.name)) {
            case "bili","bilibili" -> "Bilibili";
            case "google" -> "Google";
            case "mymemory" -> "MyMemory";
            case "edge" -> "Microsoft Edge";
            case "混元" -> tr("group.hunyuan");
            case "本地" -> tr("group.local");
            case "在线" -> tr("group.online");
            case "免费槽位1" -> tr("group.customFree");
            case "在线朗读" -> tr("s.cloudVoice");
            case "本地朗读" -> tr("s.localVoice");
            case "系统语音" -> tr("group.systemVoice");
            default -> blank(p.displayTitle())?"#"+p.slot:p.displayTitle();
        };
    }
    private void service(ApiProvider p) {
        boolean speech=voices;
        String name=providerName(p) + (subscription(p) && p.slot > 0 ? "  #" + p.slot : "");
        rows.add(ry->{
            int bh=step-2;
            var b=button(x,ry,span,bh,Component.literal(name),()->{editing=p;go(Page.PROVIDER);},(g,hover)->{
                box(g,x,ry,span,bh,hover?HOVER:PANEL);
                boolean blocked=!speech&&!d.t.freeApiEnabled&&TranslationManager.looksFree(p);
                String status=!p.enabled?"s.off":blocked?"s.blocked":ready(p,speech)?"s.enabled":"s.missing";
                int color=!p.enabled?DIM:blocked||!ready(p,speech)?WARN:MINT;
                int ty=ry+(bh-8)/2, sw=font.width(tr(status));
                g.fill(x+8,ty+2,x+12,ty+6,color);
                text(g,name,x+18,ty,span-sw-49,TEXT);
                text(g,tr(status),x+span-24-sw,ty,sw,color);
                text(g,">",x+span-13,ty,10,DIM);
            });
            tip(b,Component.literal(subscription(p) ? name + "  " + nz(speech ? p.ttsModel : p.model) : name+"   #"+(p.slot>0?p.slot:"-")));
        });
    }
    private static boolean ready(ApiProvider p,boolean speech) {
        if(speech)return p.canSpeak() && (!"sovits".equals(EngineCaps.providerKey(p)) || !blank(p.voice));
        if(LanguageSupport.isEdge(p))return !blank(p.baseUrl);
        return p.isGetType()?p.endpoint.contains("{text}"):OpenAiCompatibleProvider.readiness(p)==null;
    }
    private void auth(String header, String prefix, String mode) {
        change();
        editing.authHeader = header;
        editing.authPrefix = prefix;
        editing.authMode = mode;
        back();
    }

    private static String thinkingLabel(ThinkingMode mode) {
        return switch (mode) {
            case DEFAULT -> "s.defaultThink";
            case AUTO -> "s.autoThink";
            case DISABLED -> "s.disableThinking";
            case ENABLE_THINKING_FALSE -> "s.falseThinking";
            case EFFORT_NONE -> "s.noEffort";
            case CUSTOM -> "s.custom";
        };
    }

    private void prefer(String key, ApiProvider p, Supplier<String> current, Consumer<String> set) {
        toggle(key, () -> p.slot > 0 && Integer.toString(p.slot).equals(current.get()), selected -> {
            d.touch(p);
            set.accept(selected ? Integer.toString(p.slot) : "");
        });
    }

    private void subscriptionOptions(ApiProvider p) {
        String header = "none".equals(p.authMode) ? tr("s.noAuth") : blank(p.authHeader) ? "Bearer" : p.authHeader;
        link("s.auth", header, () -> go(Page.AUTH));
        link("s.thinking", tr(thinkingLabel(ThinkingMode.of(p))), () -> go(Page.THINKING));
        ApiProvider speech = form.speech;
        field("voice", extra(speech,"voice_name"), v -> extra(speech,"voice_name",v), blank(speech.voice) ? tr("val.auto") : speech.voice, false);
        note(tr("s.sharedHint"), DIM);
        note(tr("s.keyHelp"), WARN);
    }

    private void loadModels(boolean speech) {
        ApiProvider p = editing;
        if (form.moved() && !form.replaced && !blank(p.apiKey)) { warning=tr("s.replaceKey"); return; }
        if (!ApiEndpoint.valid(p.baseUrl)) { warning=tr("s.badUrl"); return; }
        if (blank(p.apiKey) && !"none".equals(p.authMode) && !ApiEndpoint.local(p.baseUrl)) {
            warning=tr("s.noKey"); return;
        }
        int request = ++modelRequest;
        var snapshot = SettingsDraft.copy(p, ApiProvider.class);
        speechModels = speech;
        catalog = null;
        query = "";
        go(Page.MODELS);
        java.util.concurrent.CompletableFuture.supplyAsync(() -> ModelCatalog.fetch(snapshot, speech))
                .thenAccept(result -> minecraft.execute(() -> {
                    if (minecraft.screen != this || page != Page.MODELS || request != modelRequest) return;
                    catalog = result;
                    rebuildWidgets();
                }));
    }

    private void modelRows() {
        if (catalog == null) { note(tr("s.loading"), DIM); return; }
        if (catalog.error() != null) {
            note(tr("s.unlisted") + "   " + catalog.error(), WARN);
            link("s.retry", null, () -> loadModels(speechModels));
            return;
        }
        String current = speechModels ? form.speech.ttsModel : editing.model;
        String needle = query.strip().toLowerCase(java.util.Locale.ROOT);
        for (String id : catalog.models()) {
            if (!id.toLowerCase(java.util.Locale.ROOT).contains(needle)) continue;
            link("=" + id, id.equals(current) ? tr("s.selected") : null, () -> {
                change();
                if (speechModels) form.speech.ttsModel = id; else editing.model = id;
                back();
            });
        }
        if (rows.isEmpty()) note(tr("s.noModel"), DIM);
    }

    private void modelField(boolean speech) {
        String key = speech ? "s.voiceModel" : "s.chatModel";
        rows.add(ry -> {
            int bh = step-2, tw = Math.min(span/3, Math.max(64, font.width(tr(key))+14));
            int bw = Math.max(48, font.width(tr("s.pick"))+14);
            var edit = input(x+tw, ry, span-tw-bw-3, bh, key, false);
            String initial = nz(speech ? form.speech.ttsModel : editing.model);
            edit.setMaxLength(Math.max(4096, initial.length()));
            edit.setValue(initial);
            edit.moveCursorToStart(false);
            edit.setResponder(v -> {
                if (speech) form.speech.ttsModel = v.trim(); else editing.model = v.trim();
                change();
            });
            edit.setHint(label("s.optional").copy().withStyle(net.minecraft.ChatFormatting.GRAY));
            art.add(g -> {box(g,x,ry,span-bw-3,bh,PANEL);text(g,tr(key),x+7,ry+(bh-8)/2,tw-10,TEXT);});
            addRenderableWidget(edit);
            tip(pill(x+span-bw,ry,bw,bh,"s.pick",false,()->loadModels(speech)), label("s.loadModels").copy().append("  GET /models"));
        });
    }

    private void subscriptionFields(ApiProvider p) {
        field("s.title", p.title, v -> p.title = v.strip(), tr("s.subscription"), false);
        field("url", p.baseUrl, v -> p.baseUrl = v.trim(), "https://.../v1", false);
        if (!"none".equals(p.authMode) || !blank(p.apiKey)) {
            field("apiKey", form.replaced ? p.apiKey : "", form::key, tr(blank(p.apiKey) ? "s.paste" : "s.saved"), true);
        }
        modelField(false);
        modelField(true);
        link("s.options", tr("s.advanced"), () -> go(Page.OPTIONS));
        note(tr(form.before.owner() == null ? "s.newHint" : "s.sharedHint"), DIM);
    }

    private void providerFields(ApiProvider p) {
        boolean sys=voices&&EngineCaps.providerKey(p).equals("system");
        boolean ref=voices&&EngineCaps.providerKey(p).equals("sovits");
        boolean get=!voices&&(p.isGetType() || (blank(p.baseUrl) && ("google".equals(p.name)||"mymemory".equals(p.name)))), edge=!voices&&LanguageSupport.isEdge(p);
        boolean cloud=!sys&&!ref&&!edge&&!get&&(voices?EngineCaps.providerKey(p).equals("openai_tts"):!"local".equals(p.type));
        toggle("s.use",()->p.enabled,v->{d.touch(p);p.enabled=v;});
        if(!sys&&!edge) field("url",get?p.endpoint:p.baseUrl,v->d.address(p,get,v.trim()),get?"https://.../{text}":"https://.../v1",false);
        if(!sys&&!edge&&!ref&&!get && (!voices||cloud))
            field("model",voices?p.ttsModel:p.model,v->{d.touch(p);if(voices)p.ttsModel=v.trim();else p.model=v.trim();},tr("s.modelHint"),false);
        if(!blank(p.apiKey) || (cloud && (voices||!TranslationManager.looksFree(p)))) {
            field("apiKey",d.changedKey(p)?p.apiKey:"",v->d.key(p,v),tr(blank(p.apiKey)?"s.paste":"s.saved"),true);
        }
        if(voices){
            if(ref){
                field("refAudio",p.voice,v->{d.touch(p);p.voice=v;},".wav",false);
                field("refText",extra(p,"prompt_text"),v->extra(p,"prompt_text",v),"",false);
            } else if(sys) field("voice",p.voice,v->{d.touch(p);p.voice=v;},tr("val.auto"),false);
            else field("voice",extra(p,"voice_name"),v->extra(p,"voice_name",v),blank(p.voice)?tr("val.auto"):p.voice,false);
        }
        if(!voices&&TranslationManager.looksFree(p)&&!edge)
            field("s.title",p.title,v->{d.touch(p);p.title=v;},p.name,false);
        rows.add(ry->art.add(g->{
            String state=d.needsNewKey(p)?"s.replaceKey":!p.enabled?"s.off":!ready(p,voices)?"s.missing":!voices&&!d.t.freeApiEnabled&&TranslationManager.looksFree(p)?"s.blocked":"s.enabled";
            text(g,tr(state),x+6,ry+(step-9)/2,span-10,state.equals("s.enabled")?MINT:DIM);
        }));
        if(cloud&&!TranslationManager.looksFree(p))note(tr("s.keyHelp"),WARN);
    }
    private static String extra(ApiProvider p,String key) {
        if(p.extraBody==null||p.extraBody.get(key)==null)return "";
        return String.valueOf(p.extraBody.get(key));
    }
    private void extra(ApiProvider p,String key,String value) {
        if (form == null) d.touch(p);
        if(p.extraBody==null)p.extraBody=new java.util.LinkedHashMap<>();
        if(value.isBlank()) p.extraBody.remove(key);else p.extraBody.put(key,value);
    }
    private String titleText() {
        return switch(page) {
            case RULES -> tr("s.rules"); case GLOSSARY -> tr("s.glossary");
            case HEALTH -> tr("group.rateLimitHealth"); case AUDIO -> tr("s.audio");
            case MENU -> tr("group.contextMenu"); case LOOK -> tr("group.chatAppearance");
            case SEARCH -> tr("group.chatSearch"); case POSITION -> tr("text.chatpatches.group.buttonPosition");
            case HISTORY -> tr("group.chatHistory"); case PROVIDER -> providerName(editing)+(editing.slot>0?"   #"+editing.slot:"");
            case MODELS -> tr("s.loadModels"); case OPTIONS -> tr("s.options") + (editing.slot>0?"  #" + editing.slot:"");
            case THINKING -> tr("s.thinking"); case AUTH -> tr("s.auth");
            case DETAIL -> entryName(selected);
            case EDIT -> tr(form.before.owner() == null ? "s.add" : "s.edit");
            case LANGUAGE -> tr(languageTitle);
            default -> "ChatPatches";
        };
    }
    @Override protected void init() {
        art.clear();rows.clear();
        w=Math.min(448,width-16); h=Math.min(314,height-12);
        left=(width-w)/2;top=(height-h)/2; x=left+10;span=w-20;
        int right=x+span;
        boolean sub=page.ordinal()>=4;
        boolean compact=h<265;
        int head=compact?26:33;
        int bar=compact?21:25;
        int foot=compact?29:35;
        int hy=top+head;
        int fy=top+h-foot;
        int bh=compact?19:21;
        y=hy+(sub?0:bar)+5;
        if(page==Page.SERVICES)y+=bar+3;
        if(page==Page.LANGUAGE || page==Page.MODELS){
            String hint=page==Page.MODELS?"s.modelSearch":"s.search";
            search=input(x,y,span,bar,hint,false);
            search.setMaxLength(128); search.setHint(label(hint).copy().withColor(DIM));
            search.setValue(query);search.setResponder(v->{query=v;refreshSearch=true;});
            addRenderableWidget(search);y+=bar+4;
        }
        if(sub){
            pill(x,top+(head-bh)/2,Math.max(53,font.width(tr("s.back"))+12),bh,"s.back",false,this::back);
        }else{
            if(tab==0||tab==1){
                String key=tab==0?"enableTranslate":"enableTts";
                int bw=Math.min(span/2,Math.max(84,font.width(tr(key))+40));
                toggle(right-bw,top+(head-bh)/2,bw,bh,key,()->tab==0?d.t.enabled:d.r.enabled,
                        v->{if(tab==0)d.t.enabled=v;else d.r.enabled=v;},null);
            }
            for(int i=0;i<TABS.length;i++){
                int n=i,bx=x+span*i/4,bw=x+span*(i+1)/4-bx-1;
                String key=TABS[i];
                var b=button(bx,hy,bw,bar,label(key),()->go(Page.values()[n]),(g,hover)->{
                    boolean selected=n==tab;
                    if(selected||hover)box(g,bx,hy,bw,bar,selected?0xFF213A43:PANEL);
                    if(selected)g.fill(bx,hy+bar-2,bx+bw,hy+bar,MINT);
                    int color=selected?MINT:hover?TEXT:DIM;
                    String name=tr(key);boolean drawIcon=font.width(name)+21<=bw;
                    int dx=bx+(bw-font.width(name)-(drawIcon?14:0))/2;
                    if(drawIcon) glyph(g,dx,hy+(bar-10)/2,n,color);
                    if(drawIcon)text(g,name,dx+14,hy+(bar-9)/2,bw-15,color);
                    else centered(g,name,bx,hy+(bar-9)/2,bw,color);
                });
                if(font.width(tr(key))>bw-6) tip(b,label(key));
            }
        }
        if(page==Page.SERVICES){
            int part=(span-8)/3,sy=hy+bar+4;
            pill(x,sy,part,bar-1,"s.library",library,()->switchService(true,false));
            pill(x+part+4,sy,part,bar-1,"s.translators",!library&&!voices,()->switchService(false,false));
            pill(x+2*part+8,sy,span-2*part-8,bar-1,"s.voices",!library&&voices,()->switchService(false,true));
        }
        int room=fy-y-2;
        step=page==Page.SERVICES && library ? Math.clamp(room/5,24,34) : Math.clamp(room/7,19,29);
        capacity=Math.max(1,room/step);
        content();
        first=Math.clamp(first,0,Math.max(0,rows.size()-capacity));
        for(int i=0;i<capacity && first+i<rows.size();i++) rows.get(first+i).accept(y+i*step);
        int by=fy+(foot-bh)/2;
        String submit=form != null ? "s.store" : "s.save";
        int sw=Math.min(span/3,Math.max(63,font.width(tr(submit))+16));
        int cw=Math.min(span/3,Math.max(56,font.width(tr("s.cancel"))+16));
        if(rows.size()>capacity){
            pill(x,by,21,bh,"=<",false,()->scroll(-capacity)).active=first>0;
            pill(x+100,by,21,bh,"=>",false,()->scroll(capacity)).active=first+capacity<rows.size();
            art.add(g->centered(g,(first+1)+"-"+(first+capacity)+"/"+rows.size(),x+21,by+(bh-8)/2,79,DIM));
        }
        if(page==Page.LANGUAGE || page==Page.MODELS) {
            art.add(g->text(g,tr("s.choose"),Math.max(x+126,right-font.width(tr("s.choose"))),by+(bh-8)/2,span-126,DIM));
        } else {
            pill(right-sw-cw-5,by,cw,bh,"s.cancel",false,form==null?this::cancel:this::cancelEdit);
            pill(right-sw,by,sw,bh,submit,true,form==null?this::save:this::saveEdit);
        }
        art.add(g->{
            g.fill(left+1,fy,left+w-1,fy+1,LINE);
            if(!warning.isEmpty() && rows.size()<=capacity)text(g,warning,x,by+(bh-8)/2,span-sw-cw-8,WARN);
            else if(page!=Page.LANGUAGE && page!=Page.MODELS && rows.size()<=capacity) {
                String status=form!=null ? tr("s.keyShort") : page==Page.TRANSLATE&&!d.t.enabled?tr("s.translateOff"):
                        page==Page.READ&&!d.r.enabled?tr("s.readOff"):"";
                String dirty=d.dirty?tr("s.unsaved"):"";
                int space=span-sw-cw-12;
                if (form!=null) dirty="";
                if(!dirty.isEmpty() && (status.isEmpty() || font.width(status+"   "+dirty)>space)) status=dirty;
                else if(!dirty.isEmpty()) status+="   "+dirty;
                text(g,status,x+3,by+(bh-8)/2,space,WARN);
            }
            if(sub) {
                int start=x+Math.max(53,font.width(tr("s.back"))+12)+10;
                text(g,titleText(),start,top+(head-8)/2,right-start-2,TEXT);
            } else {
                int yy=top+(head-14)/2;
                box(g,x,yy,15,14,MINT);
                glyph(g,x+3,yy+3,3,INK);
                text(g,"ChatPatches",x+21,yy+3,span/2-22,TEXT);
                if(span>320) text(g,"2.7",x+27+font.width("ChatPatches"),yy+3,26,DIM);
            }
            if(rows.size()>capacity){
                int track=step*capacity-2;
                g.fill(right+3,y,right+5,y+track,LINE);
                g.fill(right+3,y+first*track/rows.size(),right+5,y+(first+capacity)*track/rows.size(),MINT);
            }
        });
    }
    private void scroll(int amount) {
        int target=Math.clamp(first+amount,0,Math.max(0,rows.size()-capacity));
        if(target!=first){first=target;rebuildWidgets();}
    }
    @Override public boolean mouseScrolled(double mx,double my,double dx,double dy) {
        if(mx>=left && mx<left+w && my>=top && my<top+h && dy!=0 && rows.size()>capacity){
            scroll(dy>0?-1:1); return true;
        }
        return super.mouseScrolled(mx,my,dx,dy);
    }
    @Override public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
        if(event.key()==266||event.key()==267){scroll(event.key()==266?-capacity:capacity);return true;}
        return super.keyPressed(event);
    }
    @Override public void render(GuiGraphics g,int mx,int my,float delta) {
        g.fill(0,0,width,height,0x50101822);
        box(g,left+2,top+3,w,h,0x65060911);
        box(g,left,top,w,h,LINE);box(g,left+1,top+1,w-2,h-2,BG);
        for(var painter:art)painter.accept(g);
        super.render(g,mx,my,delta);
    }
    private static List<String> splitCommandPatterns(String raw) {
        List<String> out = new ArrayList<>();
        if (raw == null || raw.isBlank()) return out;
        for (String part : raw.split("[,，]+")) {
            String s = part.trim().replaceAll("\\s+", " ").toLowerCase(java.util.Locale.ROOT);
            if (s.startsWith("/")) s = s.substring(1).trim();
            if (!s.isEmpty() && !out.contains(s)) {
                out.add(s);
            }
        }
        return out;
    }

}
