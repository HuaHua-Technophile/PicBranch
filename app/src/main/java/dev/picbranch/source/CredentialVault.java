package dev.picbranch.source;

import dev.picbranch.core.LocalizedIOException;

import dev.picbranch.R;

import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.util.Arrays;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

final class CredentialVault {
    private static final String PROVIDER = "AndroidKeyStore";
    private static final String ALIAS = "dev.picbranch.share.v1";
    private static final int IV_BYTES = 12;

    private static synchronized SecretKey key(boolean create) throws GeneralSecurityException, IOException {
        KeyStore store = KeyStore.getInstance(PROVIDER);
        store.load(null);
        SecretKey existing = (SecretKey) store.getKey(ALIAS, null);
        if (existing != null) return existing;
        if (!create) throw new LocalizedIOException(R.string.pb_source_vault_key_missing);
        KeyGenerator generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, PROVIDER);
        generator.init(new KeyGenParameterSpec.Builder(ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setKeySize(256).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());
        return generator.generateKey();
    }

    static String seal(String id, SmbEndpoint endpoint) throws IOException {
        byte[] plain = endpoint.encode();
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key(true));
            cipher.updateAAD(id.getBytes(StandardCharsets.UTF_8));
            byte[] iv = cipher.getIV();
            if (iv.length != IV_BYTES) throw new LocalizedIOException(R.string.pb_source_vault_random);
            byte[] blob = Arrays.copyOf(iv, iv.length + cipher.getOutputSize(plain.length));
            cipher.doFinal(plain, 0, plain.length, blob, iv.length);
            return Base64.getEncoder().encodeToString(blob);
        } catch (GeneralSecurityException e) {
            throw new LocalizedIOException(R.string.pb_source_vault_save);
        } finally {
            Arrays.fill(plain, (byte) 0);
        }
    }

    static SmbEndpoint unseal(String id, String encoded) throws IOException {
        try {
            byte[] blob = Base64.getDecoder().decode(encoded);
            if (blob.length < IV_BYTES + 16) throw new LocalizedIOException(R.string.pb_source_vault_corrupt);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, key(false), new GCMParameterSpec(128, blob, 0, IV_BYTES));
            cipher.updateAAD(id.getBytes(StandardCharsets.UTF_8));
            byte[] plain = cipher.doFinal(blob, IV_BYTES, blob.length - IV_BYTES);
            try {
                return SmbEndpoint.decode(plain);
            } finally {
                Arrays.fill(plain, (byte) 0);
            }
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            throw new LocalizedIOException(R.string.pb_source_vault_open);
        }
    }
}
