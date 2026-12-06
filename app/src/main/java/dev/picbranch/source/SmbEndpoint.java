package dev.picbranch.source;

import dev.picbranch.core.LocalizedIOException;

import dev.picbranch.R;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.Locale;

final class SmbEndpoint implements AutoCloseable {
    final String host, share, base, domain, username;
    final int port;
    final char[] password;

    SmbEndpoint(String host, int port, String share, String base, String domain,
                String username, char[] password) throws IOException {
        this.host = host == null ? "" : host.trim().toLowerCase(Locale.ROOT);
        this.share = share == null ? "" : share;
        if (this.host.isEmpty() || this.host.matches(".*[\\s\\\\/@?#].*")
                || this.host.chars().anyMatch(Character::isISOControl)
                || !validName(this.share) || port < 1 || port > 65535) {
            throw new LocalizedIOException(R.string.pb_source_address_invalid);
        }
        this.port = port;
        this.base = normalize(base == null ? "" : base);
        this.domain = domain == null ? "" : domain;
        this.username = username == null ? "" : username;
        this.password = password == null ? new char[0] : password.clone();
    }

    static boolean validName(String name) {
        return name != null && !name.isEmpty() && !name.equals(".") && !name.equals("..")
                && name.indexOf('/') < 0 && name.indexOf('\\') < 0 && name.indexOf(':') < 0
                && !name.chars().anyMatch(Character::isISOControl);
    }

    static String normalize(String path) throws IOException {
        StringBuilder result = new StringBuilder();
        for (String part : path.replace('\\', '/').split("/")) {
            if (part.isEmpty()) continue;
            if (!validName(part)) throw new LocalizedIOException(R.string.pb_source_path_name_invalid);
            if (result.length() > 0) result.append('/');
            result.append(part);
        }
        return result.toString();
    }

    String remote(String id) throws IOException {
        String path = normalize(id);
        if (!id.equals(path)) throw new LocalizedIOException(R.string.pb_source_path_invalid);
        if (!base.isEmpty()) path = path.isEmpty() ? base : base + "/" + path;
        return path.replace('/', '\\');
    }

    byte[] encode() throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeUTF(host);
            out.writeInt(port);
            out.writeUTF(share);
            out.writeUTF(base);
            out.writeUTF(domain);
            out.writeUTF(username);
            out.writeInt(password.length);
            for (char ch : password) out.writeChar(ch);
        }
        return bytes.toByteArray();
    }

    static SmbEndpoint decode(byte[] bytes) throws IOException {
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(bytes))) {
            String host = in.readUTF();
            int port = in.readInt();
            String share = in.readUTF(), base = in.readUTF(), domain = in.readUTF(), user = in.readUTF();
            int length = in.readInt();
            if (length < 0 || length != in.available() / 2 || (in.available() & 1) != 0) {
                throw new LocalizedIOException(R.string.pb_source_vault_corrupt);
            }
            char[] password = new char[length];
            try {
                for (int i = 0; i < length; i++) password[i] = in.readChar();
                return new SmbEndpoint(host, port, share, base, domain, user, password);
            } finally {
                Arrays.fill(password, '\0');
            }
        }
    }

    @Override public void close() { Arrays.fill(password, '\0'); }
}
