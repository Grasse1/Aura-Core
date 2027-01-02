package com.yoroshi.fundamental;
import java.nio.file.*;
import java.util.*;

public class CreatorCheck {
    public static void main(String[] args) throws Exception {
        var dir=Files.createTempDirectory("creator-test");
        Path file=dir.resolve("aura-creator.uuid");
        try {
            UUID owner=UUID.randomUUID(),other=UUID.randomUUID();
            assert !Developer.authorized(file,owner,false);
            assert Developer.authorized(file,owner,true);
            assert !Developer.authorized(file,other,true);
            assert !Developer.authorized(file,other,false);
            assert Developer.authorized(file,owner,false);
            Files.writeString(file,"broken");
            assert !Developer.authorized(file,owner,true);
        } finally { Files.deleteIfExists(file); Files.deleteIfExists(dir); }
        try {
            new AuraTypes.Identity(AuraTypes.Type.SPECIAL,Optional.of(AuraTypes.Type.SPECIAL));
            throw new AssertionError("ordinary duplicate Special");
        } catch(IllegalArgumentException expected) {}
        var state=new Developer.Settings();
        assert state.absorb(0.5)==0 && state.reserve==999999.5;
        assert state.absorb(1000000)==0.5 && state.reserve==0;
        System.out.println("PASS binding, overwrite rejection, invalid config, Special rule, shield overflow");
    }
}
