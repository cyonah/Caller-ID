package zorro.dimyon.calleridentity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.json.JSONObject;
import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.zip.GZIPOutputStream;

import zorro.dimyon.calleridentity.helpers.CallsControlHelper;
import zorro.dimyon.calleridentity.helpers.CustomMethods;

public class CustomMethodsTest {

    @Test
    public void validPhoneNumbers() {
        assertTrue(CustomMethods.isValidPhoneNumber("+254712345678"));
        assertTrue(CustomMethods.isValidPhoneNumber("0712 345 678"));
        assertFalse(CustomMethods.isValidPhoneNumber("12345"));
        assertFalse(CustomMethods.isValidPhoneNumber("abc"));
    }

    @Test
    public void validOtps() {
        assertTrue(CustomMethods.isValidOTP("123456"));
        assertTrue(CustomMethods.isValidOTP("0042"));
        assertFalse(CustomMethods.isValidOTP("12"));
        assertFalse(CustomMethods.isValidOTP("12a456"));
        assertFalse(CustomMethods.isValidOTP(null));
    }

    @Test
    public void gzipRoundTripKeepsMultiByteCharacters() throws Exception {
        // Long enough to cross the decoder's read-buffer boundary with non-ASCII text
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < 2000; i++) {
            text.append("Wanjiru Ñandú 张伟 ");
        }

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (GZIPOutputStream gzip = new GZIPOutputStream(bytes)) {
            gzip.write(text.toString().getBytes(StandardCharsets.UTF_8));
        }

        assertEquals(text.toString(), CustomMethods.decodeBody(bytes.toByteArray()));
    }

    @Test
    public void plainBodyIsDecodedAsUtf8() throws Exception {
        assertEquals("Ñandú", CustomMethods.decodeBody("Ñandú".getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    public void spamDetection() throws Exception {
        JSONObject normal = new JSONObject().put("callerName", "Jane");
        JSONObject spam = new JSONObject().put("isSpamCall", true).put("spamType", "Telemarketer");
        JSONObject top = new JSONObject().put("isSpamCall", true).put("spamType", "TOP SPAMMER");

        assertFalse(CallsControlHelper.isSpam(null));
        assertFalse(CallsControlHelper.isSpam(normal));
        assertTrue(CallsControlHelper.isSpam(spam));
        assertFalse(CallsControlHelper.isTopSpam(spam));
        assertTrue(CallsControlHelper.isTopSpam(top));
    }
}
