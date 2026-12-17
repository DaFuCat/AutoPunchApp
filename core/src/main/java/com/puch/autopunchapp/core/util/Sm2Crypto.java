package com.puch.autopunchapp.core.util;

import com.puch.autopunchapp.core.R;

import org.bouncycastle.asn1.gm.GMNamedCurves;
import org.bouncycastle.asn1.x9.X9ECParameters;
import org.bouncycastle.crypto.digests.SM3Digest;
import org.bouncycastle.crypto.engines.SM2Engine;
import org.bouncycastle.crypto.params.ECDomainParameters;
import org.bouncycastle.crypto.params.ECPublicKeyParameters;
import org.bouncycastle.crypto.params.ParametersWithRandom;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.bouncycastle.math.ec.ECCurve;
import org.bouncycastle.math.ec.ECPoint;
import org.bouncycastle.util.encoders.Hex;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.security.Security;

public class Sm2Crypto {

    private static final String PUBLIC_KEY_HEX =
            "04986bd6da083b028afd8e272d59cf7eba39b1ff2eaccc197022dbd198c36a71ea9f2ad8f6257580fec98b9c3e3d21a92e9c38eba3b846811e0816e0dc54d8e13e";

    static {
        Security.addProvider(new BouncyCastleProvider());
    }

    public static String encrypt(String plainText) throws Exception {
        X9ECParameters sm2ECParameters = GMNamedCurves.getByName("sm2p256v1");
        ECDomainParameters domainParams = new ECDomainParameters(
                sm2ECParameters.getCurve(),
                sm2ECParameters.getG(),
                sm2ECParameters.getN()
        );

        ECCurve curve = sm2ECParameters.getCurve();
        ECPoint pubPoint = curve.decodePoint(Hex.decode(PUBLIC_KEY_HEX));
        ECPublicKeyParameters pubKeyParams = new ECPublicKeyParameters(pubPoint, domainParams);

        byte[] plainData = plainText.getBytes(StandardCharsets.UTF_8);
        SecureRandom random = new SecureRandom();

        SM2Engine engine = new SM2Engine(new SM3Digest(), SM2Engine.Mode.C1C3C2);
        engine.init(true, new ParametersWithRandom(pubKeyParams, random));
        byte[] cipherData = engine.processBlock(plainData, 0, plainData.length);

        return Hex.toHexString(cipherData);
    }
}
