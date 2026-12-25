package lampas2overrides.lootrfastframes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

class LootrFastFramesTagTest {

	private static final String TAG_PATH = "data/fastitemframes/tags/entity_type/item_frames.json";

	@Test
	void lootrItemFrameTagEntryIsOptional() throws IOException {
		JsonObject tag;
		try (InputStream stream = LootrFastFramesTagTest.class.getClassLoader().getResourceAsStream(TAG_PATH)) {
			assertNotNull(stream, TAG_PATH + " must be present on the classpath");
			tag = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
		}

		assertFalse(tag.has("replace") && tag.get("replace").getAsBoolean(),
				"tag must append to Fast Item Frames' vanilla frame entries rather than replacing them");

		JsonArray values = tag.getAsJsonArray("values");
		assertNotNull(values, "tag must declare a values array");
		assertEquals(1, values.size());

		JsonElement entryElement = values.get(0);
		assertTrue(entryElement.isJsonObject(),
				"lootr:item_frame entry must be an object with required=false so the tag still loads without Lootr");
		JsonObject entry = entryElement.getAsJsonObject();
		assertEquals("lootr:item_frame", entry.get("id").getAsString());
		assertTrue(entry.has("required"), "entry must explicitly set required=false");
		assertFalse(entry.get("required").getAsBoolean(), "lootr:item_frame entry must be optional");
	}
}
