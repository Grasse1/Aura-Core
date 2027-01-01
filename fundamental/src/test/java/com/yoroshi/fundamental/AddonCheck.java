package com.yoroshi.fundamental;
import net.minecraft.nbt.CompoundTag;
import java.util.*;
public class AddonCheck {
 public static void main(String[] args) {
  var t=new CompoundTag();Practice.setXP(t,1000);
  AuraTypes.AbilityProvider bad=(p,id)->{throw new NoClassDefFoundError("simulated addon");};
  AuraTypes.AbilityProvider good=(p,id)->Arrays.asList(null,"","OK");
  AuraTypes.registerAbilities(bad);
  AuraTypes.registerAbilities(good);
  AuraTypes.registerAbilities(good);
  var out=AuraTypes.snapshot(null,t);
  assert out.getString("Ability0").equals("OK") && !out.contains("Ability1");
  assert !AuraTypes.unregisterAbilities(bad) && AuraTypes.unregisterAbilities(good);
  System.out.println("PASS addon isolation");
 }
}
