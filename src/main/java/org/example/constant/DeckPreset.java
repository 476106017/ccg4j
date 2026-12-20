package org.example.constant;

import org.example.card.ccg.bishop.amulet.GoldenBell;
import org.example.card.ccg.bishop.follow.*;
import org.example.card.ccg.bishop.spell.BlackenedScripture;
import org.example.card.ccg.fairy.amulet.FirespriteGrove;
import org.example.card.ccg.fairy.amulet.FlowerOfFairies;
import org.example.card.ccg.fairy.amulet.ForestSymphony;
import org.example.card.ccg.fairy.amulet.WoodOfBrambles;
import org.example.card.ccg.mage.follow.*;
import org.example.card.ccg.mage.spell.*;
import org.example.card.Card;
import org.example.card._derivant.Derivant;
import org.example.card.anime.chainsawman.follow.ChainsawMan;
import org.example.card.anime.chainsawman.follow.DarkDemon;
import org.example.card.anime.chainsawman.follow.Makima;
import org.example.card.anime.deathnote.equipment.DeathNote;
import org.example.card.anime.deathnote.follow.Lawliet;
import org.example.card.anime.deathnote.follow.YagamiLight;
import org.example.card.anime.jojo.follow.EnricoPucci;
import org.example.card.anime.jojo.follow.JolyneCujoh;
import org.example.card.anime.jojo.follow.KujoJotaro;
import org.example.card.ccg.druid.spell.*;
import org.example.card.ccg.fairy.Alisa;
import org.example.card.ccg.fairy.amulet.*;
import org.example.card.ccg.fairy.follow.*;
import org.example.card.ccg.fairy.spell.*;
import org.example.card.ccg.festival.follow.*;
import org.example.card.ccg.festival.spell.hsyg;
import org.example.card.ccg.festival.spell.tbcz;
import org.example.card.ccg.festival.spell.yejs;
import org.example.card.ccg.festival.spell.zxsh;
import org.example.card.ccg.hunter.Rexxar;
import org.example.card.ccg.hunter.equipment.HarpoonGun;
import org.example.card.ccg.hunter.follow.*;
import org.example.card.ccg.hunter.spell.*;
import org.example.card.ccg.mage.follow.WandThief;
import org.example.card.ccg.mage.spell.DimensionShift;
import org.example.card.ccg.mage.spell.DreamComeTrue;
import org.example.card.ccg.mage.spell.MagicTrick;
import org.example.card.ccg.mage.spell.RimefireBolt;
import org.example.card.ccg.necromancer.Luna;
import org.example.card.ccg.necromancer.amulet.*;
import org.example.card.ccg.necromancer.follow.*;
import org.example.card.ccg.necromancer.spell.*;
import org.example.card.ccg.nemesis.Yuwan;
import org.example.card.ccg.nemesis.amulet.Acceleratium;
import org.example.card.ccg.nemesis.amulet.NilpotentEntity;
import org.example.card.ccg.nemesis.follow.ImmortalAegis;
import org.example.card.ccg.nemesis.spell.*;
import org.example.card.ccg.neutral.ThePlayer;
import org.example.card.ccg.neutral.amulet.PathToPurgatory;
import org.example.card.ccg.neutral.amulet.TestOfStrength;
import org.example.card.ccg.neutral.follow.*;
import org.example.card.ccg.neutral.spell.*;
import org.example.card.ccg.rogue.follow.LabRecruiter;
import org.example.card.ccg.rogue.spell.Preparation;
import org.example.card.ccg.rogue.spell.Shadowstep;
import org.example.card.ccg.sts.Intruder;
import org.example.card.ccg.sts.amulet.Barricade;
import org.example.card.ccg.sts.amulet.DemonForm;
import org.example.card.ccg.sts.amulet.Inflame;
import org.example.card.ccg.sts.amulet.NoxiousFumes;
import org.example.card.ccg.sts.spell.*;
import org.example.card.ccg.vampire.amulet.BloodfedFlowerbed;
import org.example.card.ccg.vampire.amulet.RestlessParish;
import org.example.card.ccg.vampire.follow.AmblingWraith;
import org.example.card.ccg.vampire.follow.BriaredVampire;
import org.example.card.ccg.vampire.follow.ParaceliseDemonOfGreed;
import org.example.card.ccg.vampire.follow.ShowdownDemon;
import org.example.card.ccg.vampire.spell.*;
import org.example.card.dota.equipment.*;
import org.example.card.dota.follow.*;
import org.example.card.dota.spell.RoosterCrow;
import org.example.card.dota.spell.TeleportToBattleGround;
import org.example.card.other.rule.amulet.MahjongTable;
import org.example.card.other.test.folow.TestFollow;
import org.example.card.paripi.Kongming;
import org.example.card.paripi.follow.CallingOtaku;
import org.example.card.paripi.follow.DiscoZombie;
import org.example.card.paripi.follow.LowKeyTalentScouts;
import org.example.card.paripi.follow.OpeningAct;
import org.example.card.ccg.druid.follow.AvianaDeathshadow;
import org.example.card.paripi.spell.BorrowingArrows;
import org.example.card.chs.Damnation;
import org.example.card.ccg.sts.amulet.DevaForm;
import org.example.card.paripi.follow.DragonTailMan;
import org.example.card.paripi.follow.EarthMagicians;
import org.example.card.ccg.sts.amulet.Envenom;
import org.example.card.ccg.mage.spell.FatesHand;
import org.example.card.ccg.mage.spell.IceBarrier;
import org.example.card.ccg.mage.spell.Insight;
import org.example.card.paripi.follow.JoangleTheActor;
import org.example.card.ccg.sts.amulet.MasterReality;
import org.example.card.paripi.amulet.OutOfThinAir;
import org.example.card.paripi.follow.PartyServant;
import org.example.card.paripi.amulet.PeerPressure;
import org.example.card.ccg.nemesis.amulet.PrimeNumberShield;
import org.example.card.paripi.amulet.Sekiheihatijin;
import org.example.card.ccg.sts.amulet.TimeEater;
import org.example.card.ccg.sts.amulet.不休陀螺;
import org.example.game.Leader;
import org.example.system.Database;
import org.example.system.util.Maps;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 预置牌组
 */
public class DeckPreset {

    public static final Map<String,List<Class<? extends Card>>> decks = new HashMap<>();
    public static final Map<String,Class<? extends Leader>> deckLeader = new HashMap<>();
    static {
        decks.put("默认",List.of(
            Bahamut.class, DarkSnare.class, TestOfStrength.class, AmbitiousGoblinMage.class,Hamsa.class,
            ColdlightOracle.class, MysticRing.class, TravelerGoblin.class, Zelgenea.class, PlanetaryFracture.class,

            MahjongTable.class, LabRecruiter.class, Preparation.class, Shadowstep.class, Damnation.class,
            ImmortalAegis.class, CalamitysGenesis.class, Lawliet.class, YagamiLight.class, DeathNote.class,

            ChainsawMan.class, DarkDemon.class, Makima.class, AirboundBarrage.class, ErosiveAnnihilation.class,
            Chronos.class,ForestGenesis.class, HeroicResolve.class,NaturesGuidance.class, PixieMischief.class,

            SylvanJustice.class,AncientElf.class,FairyWhisperer.class,InsectLord.class,PhantombloomPredator.class,
            QueenOfTheForest.class, FirespriteGrove.class, FlowerOfFairies.class, ForestSymphony.class, WoodOfBrambles.class
        ));
        deckLeader.put("默认", Yuwan.class);
        decks.put("妖精",List.of(
            Bahamut.class, TestOfStrength.class, AmbitiousGoblinMage.class, AmbitiousGoblinMage.class,Hamsa.class,
            TravelerGoblin.class, TravelerGoblin.class, TravelerGoblin.class, Zelgenea.class, Zelgenea.class,

            MysticRing.class, PlanetaryFracture.class, FirespriteGrove.class, HeroicResolve.class,HeroicResolve.class,
            Rhinoceroach.class, FlowerOfFairies.class, FlowerOfFairies.class, ForestSymphony.class, Chronos.class,

            WoodOfBrambles.class, WoodOfBrambles.class, PixieMischief.class, AncientElf.class, AncientElf.class,
            FairyWhisperer.class,FairyWhisperer.class, InsectLord.class,InsectLord.class, ErosiveAnnihilation.class,

            PhantombloomPredator.class,PhantombloomPredator.class,QueenOfTheForest.class,QueenOfTheForest.class,NaturesGuidance.class,
            AirboundBarrage.class, AirboundBarrage.class, AirboundBarrage.class, ForestGenesis.class, ForestGenesis.class
        ));
        deckLeader.put("妖精", Alisa.class);
        decks.put("虫妖",List.of(
            SpringGreenProtection.class, SpringGreenProtection.class, SpringGreenProtection.class,WoodOfBrambles.class, WoodOfBrambles.class,
            QueenOfTheForest.class, QueenOfTheForest.class, QueenOfTheForest.class,PredatoryMight.class, PredatoryMight.class,
            Rhinoceroach.class, Rhinoceroach.class, Rhinoceroach.class,PixieMischief.class, PixieMischief.class,
            GoblinMage.class, GoblinMage.class, GoblinMage.class,AncientElf.class, AncientElf.class,
            AirboundBarrage.class, AirboundBarrage.class, AirboundBarrage.class,FirespriteGrove.class, FirespriteGrove.class,
            FairyCircle.class, FairyCircle.class, FairyCircle.class,AriasWhirlwind.class, AriasWhirlwind.class,
            NaturesGuidance.class, NaturesGuidance.class, NaturesGuidance.class, AngelicSnipe.class, AngelicSnipe.class,
            FlowerOfFairies.class, FlowerOfFairies.class, FlowerOfFairies.class, ArborealCore.class, ArborealCore.class
            ));
        deckLeader.put("虫妖", Alisa.class);
        decks.put("弃牌鬼",List.of(
            BloodfedFlowerbed.class, BloodfedFlowerbed.class, BloodfedFlowerbed.class,RestlessParish.class, RestlessParish.class,RestlessParish.class,
            AmblingWraith.class, AmblingWraith.class, AmblingWraith.class,BriaredVampire.class, BriaredVampire.class,BriaredVampire.class,
            ParaceliseDemonOfGreed.class, ParaceliseDemonOfGreed.class, ParaceliseDemonOfGreed.class,ShowdownDemon.class, ShowdownDemon.class,ShowdownDemon.class,
            EternalContract.class, EternalContract.class, EternalContract.class,FullMoonLeap.class, FullMoonLeap.class,FullMoonLeap.class,
            GiftForBloodkin.class, GiftForBloodkin.class, GiftForBloodkin.class, RazoryClaw.class, RazoryClaw.class,RazoryClaw.class,
            RoomServiceDemon.class, RoomServiceDemon.class, RoomServiceDemon.class,AngelicSnipe.class, AngelicSnipe.class,AngelicSnipe.class,
            AlteredFate.class, AlteredFate.class, MurderousApplication.class,MurderousApplication.class
        ));
        decks.put("死灵术士",List.of(
            CoffinOfTheUnknownSoul.class, CursedCoin.class, DiedParty.class, GloamingTombs.class, HauntedHouse.class,
            BoneFanatic.class, BoneFanatic.class, CorpseBride.class, CorpseBride.class, DarkfallenNeophyte.class,
            DarkfallenNeophyte.class, Deathmolder.class, HuginnMuninn.class, HuginnMuninn.class, InnGhosthound.class,
            InnGhosthound.class, MalignantHorror.class, MalignantHorror.class, MeatGrinder.class, MeatGrinder.class,
            MinoDaydreamingReaper.class, MinoDaydreamingReaper.class, NerubianSwarmguard.class, RulenyeScreamingSilence.class, SoulStealer.class,
            Thoth.class, BloodTap.class, BoneAshBibimbap.class, CorralSouls.class, CorralSouls.class,
            DeathlyTyrantsFeast.class, HearseDrift.class, PlaguedGrain.class, SoulConversion.class, TombGuardians.class,
            TombGuardians.class, TributeSummon.class, Zelgenea.class, MintheOfUnderworld.class, StygianDemise.class
        ));
        deckLeader.put("死灵术士", Luna.class);
        decks.put("无限造物",List.of(
            Acceleratium.class, Acceleratium.class, Acceleratium.class, ArtifactScan.class, ArtifactScan.class,
            ArtifactScan.class, ArtifactCall.class, ArtifactCall.class, ArtifactCall.class, AugmentationBestowal.class,
            AugmentationBestowal.class, AugmentationBestowal.class, Biofabrication.class, Biofabrication.class, Biofabrication.class,
            Focus.class, Mechanization.class, Mechanization.class, Mechanization.class, Metaproduction.class,
            Metaproduction.class, Metaproduction.class, Syntonization.class, Syntonization.class, Syntonization.class,
            Scavenge.class, Scavenge.class, NilpotentEntity.class, NilpotentEntity.class, PathToPurgatory.class,
            PrimeNumberShield.class, PrimeNumberShield.class, CalamitysGenesis.class, CalamitysGenesis.class, ImmortalAegis.class,
            ImmortalAegis.class, Focus.class, Focus.class, Scavenge.class, NilpotentEntity.class
        ));
        deckLeader.put("无限造物", Yuwan.class);
        // 随从 25 / 装备 9 / 法术 6：原来装备 13 张、随从只有 21 张，经常抽到装备却没有随从可装
        decks.put("dota",List.of(
            Roshan.class, Nevermore.class,Nevermore.class,Nevermore.class, FacelessVoid.class,FacelessVoid.class,FacelessVoid.class,
            DefenceTower.class,DefenceTower.class,DefenceTower.class,Slark.class,Slark.class,
            KingLeoric.class, KingLeoric.class, KingLeoric.class,
            PhantomAssassin.class, PhantomAssassin.class, PhantomAssassin.class,Alchemist.class,Alchemist.class,
            ShadowShaman.class,ShadowShaman.class,ShadowShaman.class,Zelgenea.class,Zelgenea.class,
            RoosterCrow.class, RoosterCrow.class, RoosterCrow.class,
            TeleportToBattleGround.class, TeleportToBattleGround.class, TeleportToBattleGround.class,
            Vanguard.class, Vanguard.class, PoorMansSheild.class, PoorMansSheild.class, DragonHeart.class,
            MaskOfMadness.class, ArcaneBoots.class, ArcaneBoots.class, DivineRapier.class
        ));
        decks.put("派对咖",List.of(
            CallingOtaku.class, CallingOtaku.class, CallingOtaku.class, OutOfThinAir.class, OutOfThinAir.class,
            OpeningAct.class, OpeningAct.class, OpeningAct.class, EarthMagicians.class, EarthMagicians.class,
            EarthMagicians.class, DragonTailMan.class, DragonTailMan.class, LowKeyTalentScouts.class, LowKeyTalentScouts.class,
            LowKeyTalentScouts.class, JoangleTheActor.class, JoangleTheActor.class, JoangleTheActor.class, DiscoZombie.class,
            DiscoZombie.class, DiscoZombie.class, BorrowingArrows.class, BorrowingArrows.class, BorrowingArrows.class,
            PartyServant.class, PartyServant.class, PartyServant.class, PeerPressure.class, PeerPressure.class,
            Sekiheihatijin.class, GoblinMage.class, GoblinMage.class, ColdlightOracle.class, ColdlightOracle.class,
            fzcf.class, fzcf.class, Hamsa.class, ylxs.class, ylxs.class
        ));
        deckLeader.put("派对咖", Kongming.class);

        decks.put("野兽猎",List.of(
            InsatiableDevourer.class, InsatiableDevourer.class, IrondeepTrogg.class,IrondeepTrogg.class,Peasant.class,Peasant.class,
            PrinceRenathal.class, SireDenathrius.class, HarpoonGun.class,HarpoonGun.class, BeaststalkerTavish.class, AzsharanSaber.class,
            BarakKodobane.class, HuntsmanAltimor.class, BattyGuest.class,BattyGuest.class,Hydralodon.class,KingKrush.class,
            K90tron.class, K90tron.class, MountainBear.class,MountainBear.class,PetCollector.class,PetCollector.class,
            SpiritPoacher.class, SpiritPoacher.class, TheRatKing.class,WingCommanderIchman.class, DoggieBiscuit.class,DoggieBiscuit.class,
            FrenziedFangs.class, FrenziedFangs.class, RammingMount.class,RammingMount.class, Tracking.class,Tracking.class,
            Aralon.class,Aralon.class, WildSpirits.class, WildSpirits.class
        ));
        deckLeader.put("野兽猎", Rexxar.class);

        decks.put("凯子德",List.of(
            TheKeyDraw.class, Barnes.class, KaelthasSunstrider.class, KaelthasSunstrider.class, Focus.class,
            Focus.class, AquaticForm.class, AquaticForm.class, BiologyProject.class, BiologyProject.class,
            LightningBloom.class, LightningBloom.class, MiracleGrowth.class, MiracleGrowth.class, MoonlitGuidance.class,
            MoonlitGuidance.class, MoonlitGuidance.class, Naturalize.class, Naturalize.class, Naturalize.class,
            UltimateInfestation.class, UltimateInfestation.class, TheCoin.class, TheCoin.class, AngelicSnipe.class,
            AngelicSnipe.class, DimensionShift.class, DimensionShift.class, DreamComeTrue.class, DreamComeTrue.class,
            DreamComeTrue.class, AvianaDeathshadow.class, MagicTrick.class, MagicTrick.class, Insight.class,
            Insight.class, FatesHand.class, FatesHand.class, IceBarrier.class, IceBarrier.class
        ));

        decks.put("杀戮尖塔",List.of(
            Strike.class, Strike.class, Strike.class, Defend.class, Defend.class,
            Defend.class, Barricade.class, Barricade.class, DemonForm.class, DemonForm.class,
            Inflame.class, Inflame.class, Angry.class, Angry.class, Angry.class,
            Armaments.class, Armaments.class, SwordBoomerang.class, SwordBoomerang.class, SwordBoomerang.class,
            DeadlyPoison.class, DeadlyPoison.class, DeadlyPoison.class, NoxiousFumes.class, NoxiousFumes.class,
            Catalyst.class, Catalyst.class, Envenom.class, Envenom.class, DevaForm.class,
            DevaForm.class, 不休陀螺.class, 不休陀螺.class, MasterReality.class, MasterReality.class,
            TimeEater.class, AngelicSnipe.class, AngelicSnipe.class, MysticRing.class, MysticRing.class
        ));
        deckLeader.put("杀戮尖塔", Intruder.class);
        decks.put("jojo",List.of(
            EnricoPucci.class, EnricoPucci.class, EnricoPucci.class, JolyneCujoh.class, JolyneCujoh.class,
            JolyneCujoh.class, KujoJotaro.class, KujoJotaro.class, KujoJotaro.class, TravelerGoblin.class,
            TravelerGoblin.class, Peasant.class, Peasant.class, ccgm.class, ccgm.class,
            AmbitiousGoblinMage.class, AmbitiousGoblinMage.class, Hamsa.class, Hamsa.class, yyzls.class,
            yyzls.class, ygjs.class, ygjs.class, ColdlightOracle.class, GoblinMage.class,
            GoblinMage.class, yyjba.class, yyjba.class, jzgz.class, jzgz.class,
            Bazzalan.class, zyfn.class, zyfn.class, ylxs.class, ylxs.class,
            Zelgenea.class, AngelicSnipe.class, AngelicSnipe.class, MysticRing.class, MysticRing.class
        ));
                decks.put("耶拉教", List.of(
                                TenderRabbitHealer.class, TenderRabbitHealer.class, TenderRabbitHealer.class,
                                GoldenBell.class, GoldenBell.class, GoldenBell.class,
                                Mechagoblin.class, Mechagoblin.class, Mechagoblin.class,
                                HoverboardMercenary.class, HoverboardMercenary.class, HoverboardMercenary.class,
                                UnicornKnight.class, UnicornKnight.class, UnicornKnight.class,
                                MachineFalcon.class, MachineFalcon.class,
                                RobowhipReverend.class, RobowhipReverend.class, RobowhipReverend.class,
                                BlackenedScripture.class, BlackenedScripture.class,
                                IronknuckleNun.class, IronknuckleNun.class, IronknuckleNun.class,
                                Lyles.class, Lyles.class, Lyles.class,
                                Limon.class,
                                Kurt.class, Kurt.class, Kurt.class,
                                ElanaPurePrayer.class, ElanaPurePrayer.class, ElanaPurePrayer.class,
                                DeLaFille.class, DeLaFille.class, DeLaFille.class,
                                Hector.class, Hector.class));
                decks.put("增幅巫师", List.of(
                                Insight.class, Insight.class, Insight.class,
                                AngelicSnipe.class, AngelicSnipe.class, AngelicSnipe.class,
                                MagicTrick.class, MagicTrick.class, MagicTrick.class,
                                SpellOfYinAndYang.class, SpellOfYinAndYang.class, SpellOfYinAndYang.class,
                                KaleidoscopicGlow.class, KaleidoscopicGlow.class, KaleidoscopicGlow.class,
                                StoryOfALifetime.class, StoryOfALifetime.class, StoryOfALifetime.class,
                                FatesHand.class, FatesHand.class, FatesHand.class,
                                ChakramWizard.class, ChakramWizard.class, ChakramWizard.class,
                                CrystalFencer.class, CrystalFencer.class, CrystalFencer.class,
                                Meltina.class, Meltina.class, Meltina.class,
                                QuartzWitch.class, QuartzWitch.class, QuartzWitch.class,
                                DimensionShift.class, DimensionShift.class, DimensionShift.class,
                                AngelicBlessing.class, AngelicBlessing.class,
                                GrimoireSorcerer.class, GrimoireSorcerer.class));
        decks.put("test",List.of(
            SwordBoomerang.class,SwordBoomerang.class, SwordBoomerang.class,SwordBoomerang.class, SwordBoomerang.class,
            SwordBoomerang.class, SwordBoomerang.class, SwordBoomerang.class, SwordBoomerang.class,SwordBoomerang.class
        ));
        decks.put("传奇音乐节",List.of(
            ccgm.class, ccgm.class, ccgm.class, dbzwtn.class, fzcf.class,
            fzcf.class, fzcf.class, gjdyz.class, gjdyz.class, jpzr.class,
            jpzr.class, kyj.class, kyj.class, ltstt.class, ltstt.class,
            rcclz.class, rcclz.class, jzgz.class, jzgz.class, sysfze.class,
            sysfze.class, ygjs.class, ygjs.class, ygjs.class, ylxs.class,
            ylxs.class, yyjba.class, yyjba.class, yyzls.class, yyzls.class,
            yyzls.class, zyfn.class, zyfn.class, yejs.class, yejs.class,
            zxsh.class, zxsh.class, ccyyt.class, hsyg.class, tbcz.class
        ));
    }
    public static List describe(){
        List<Map<String,Object>> deckInfo = new ArrayList<>();
        decks.forEach((name,cardClassList)-> {
            final List<? extends Card> prototypes = cardClassList.stream().map(Database::getPrototype).toList();
            Leader leader;
            try {
                Class<? extends Leader> leaderClass = DeckPreset.deckLeader.get(name);
                if(leaderClass==null){
                    leaderClass = ThePlayer.class;
                }
                leader = leaderClass.getDeclaredConstructor().newInstance();
            } catch (Exception e) {
                e.printStackTrace();
                throw new RuntimeException(e);
            }
            deckInfo.add(Maps.newMap("name", name, "leader", leader,"deck", prototypes));
        });
        return deckInfo;
    }
}
