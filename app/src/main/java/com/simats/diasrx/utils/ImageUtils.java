package com.simats.diasrx.utils;
 
import android.content.Context;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.widget.ImageView;
import androidx.core.content.ContextCompat;
import com.bumptech.glide.Glide;
import com.simats.diasrx.R;
import com.simats.diasrx.network.SessionManager;
import java.io.File;

public class ImageUtils {

    /**
     * Centralized method to load user avatars across the app.
     * Handles local unique files, fallback to old files, and cache-busting.
     */
    public static void loadAvatar(Context context, ImageView imageView, String imageUrl) {
        if (imageView == null || context == null) return;

        SessionManager sessionManager = new SessionManager(context);
        String userId = sessionManager.getUserId();
        
        // 1. Resolve the correct local file path with Fallback Logic
        String resolvedUrl = imageUrl;
        
        // If the URL is empty or points to a local file, we apply the unique filename logic
        boolean isLocalOrEmpty = imageUrl == null || imageUrl.isEmpty() || imageUrl.equalsIgnoreCase("null") || imageUrl.startsWith("file://");
        
        if (isLocalOrEmpty && userId != null && !userId.isEmpty()) {
            File uniqueFile = new File(context.getFilesDir(), "profile_photo_" + userId + ".jpg");
            File oldFile = new File(context.getFilesDir(), "profile_photo.jpg");

            if (uniqueFile.exists()) {
                resolvedUrl = Uri.fromFile(uniqueFile).toString();
            } else if (oldFile.exists()) {
                resolvedUrl = Uri.fromFile(oldFile).toString();
            }
        }

        boolean isValidUrl = resolvedUrl != null && !resolvedUrl.isEmpty() && !resolvedUrl.equalsIgnoreCase("null");

        if (isValidUrl) {
            // 2. Prepare Cache-Busting URL
            String finalUrl = resolvedUrl.contains("?") 
                ? resolvedUrl + "&t=" + System.currentTimeMillis() 
                : resolvedUrl + "?t=" + System.currentTimeMillis();

            // 3. Load with Glide
            Glide.with(context)
                .load(finalUrl)
                .placeholder(R.drawable.ic_person)
                .error(R.drawable.ic_person)
                .into(imageView);

            // 4. Clear tint and padding for real images
            imageView.setImageTintList(null);
            imageView.setPadding(0, 0, 0, 0);
            imageView.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
            
        } else {
            // 5. Fallback: Show default icon with cyan tint and padding
            imageView.setImageResource(R.drawable.ic_person);
            
            // Standardizing on colorPrimary for all dashboards
            imageView.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(context, R.color.colorPrimary)));
            
            int padding = (int) (8 * context.getResources().getDisplayMetrics().density);
            imageView.setPadding(padding, padding, padding, padding);
            imageView.setScaleType(android.widget.ImageView.ScaleType.CENTER_INSIDE);
        }
    }
}
