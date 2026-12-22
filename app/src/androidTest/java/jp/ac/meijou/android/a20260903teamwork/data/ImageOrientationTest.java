package jp.ac.meijou.android.a20260903teamwork.data;

import static org.junit.Assert.assertEquals;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.ExifInterface;
import android.net.Uri;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.File;
import java.io.FileOutputStream;

@RunWith(AndroidJUnit4.class)
public class ImageOrientationTest {
    private void check(int width, int height, int orientation, int expectedWidth, int expectedHeight) throws Exception {
        var context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        File file = File.createTempFile("photo", ".jpg", context.getCacheDir());
        try {
            try (var out = new FileOutputStream(file)) {
                Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        .compress(Bitmap.CompressFormat.JPEG, 90, out);
            }
            var exif = new ExifInterface(file.getPath());
            exif.setAttribute(ExifInterface.TAG_ORIENTATION, String.valueOf(orientation));
            exif.saveAttributes();
            byte[] bytes = StorageRepository.compress(context, Uri.fromFile(file));
            Bitmap result = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
            assertEquals(expectedWidth, result.getWidth());
            assertEquals(expectedHeight, result.getHeight());
        } finally {
            file.delete();
        }
    }

    @Test public void portraitPhotosStayUprightAndLargeOnesShrink() throws Exception {
        check(400, 200, ExifInterface.ORIENTATION_ROTATE_90, 200, 400);
        check(3200, 1600, ExifInterface.ORIENTATION_ROTATE_90, 800, 1600);
        check(400, 200, ExifInterface.ORIENTATION_NORMAL, 400, 200);
    }
}
