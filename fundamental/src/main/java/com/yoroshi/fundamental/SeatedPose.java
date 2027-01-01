package com.yoroshi.fundamental;

import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;

public final class SeatedPose {
    private SeatedPose() {}

    public static void apply(PlayerModel<?> m,float t,float age) {
        float breath=Meditation.breath(age);
        pose(m.head,.28f+.025f*breath,0,0,t);
        pose(m.body,.055f+.018f*breath,0,0,t);
        pose(m.rightLeg,-1.48f,.55f,.05f,t);
        pose(m.leftLeg,-1.48f,-.55f,-.05f,t);
        pose(m.rightArm,-.68f+.035f*breath,-.29f,.05f,t);
        pose(m.leftArm,-.68f+.035f*breath,.29f,-.05f,t);
        m.hat.copyFrom(m.head);
        m.jacket.copyFrom(m.body);
        m.rightSleeve.copyFrom(m.rightArm);
        m.leftSleeve.copyFrom(m.leftArm);
        m.rightPants.copyFrom(m.rightLeg);
        m.leftPants.copyFrom(m.leftLeg);
    }

    private static void pose(ModelPart part,float x,float y,float z,float t) {
        part.xRot+=(x-part.xRot)*t;
        part.yRot+=(y-part.yRot)*t;
        part.zRot+=(z-part.zRot)*t;
    }
}
