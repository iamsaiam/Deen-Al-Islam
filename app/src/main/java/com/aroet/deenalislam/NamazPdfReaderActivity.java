package com.aroet.deenalislam;

import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.pdf.PdfRenderer;
import android.util.LruCache;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.Executors;

public class NamazPdfReaderActivity extends AppCompatActivity {

    public static final String EXTRA_TITLE = "pdf_title";
    public static final String EXTRA_ASSET_PATH = "pdf_asset_path";

    private PdfPageAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_namaz_pdf_reader);

        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        Toolbar toolbar = findViewById(R.id.pdfToolbar);
        View root = findViewById(R.id.pdfReaderRoot);
        View header = findViewById(R.id.pdfHeader);
        final int headerTopPadding = header.getPaddingTop();
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            header.setPadding(header.getPaddingLeft(), headerTopPadding + systemBars.top,
                    header.getPaddingRight(), header.getPaddingBottom());
            v.setPadding(v.getPaddingLeft(), 0, v.getPaddingRight(), systemBars.bottom);
            return insets;
        });
        ViewCompat.requestApplyInsets(root);

        WindowInsetsControllerCompat insetsController =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        insetsController.setAppearanceLightStatusBars(false);
        toolbar.setTitle(getIntent().getStringExtra(EXTRA_TITLE));
        toolbar.setNavigationOnClickListener(v -> finish());

        String assetPath = getIntent().getStringExtra(EXTRA_ASSET_PATH);
        if (assetPath == null || assetPath.trim().isEmpty()) {
            Toast.makeText(this, "Guide unavailable", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        try {
            File pdfFile = copyAssetToCache(assetPath);
            PdfRenderer renderer = openRenderer(pdfFile);
            RecyclerView pages = findViewById(R.id.rvPdfPages);
            LinearLayoutManager layoutManager = new LinearLayoutManager(this);
            layoutManager.setInitialPrefetchItemCount(4);
            pages.setLayoutManager(layoutManager);
            pages.setItemViewCacheSize(4);
            int renderWidthPx = getResources().getDisplayMetrics().widthPixels
                    - (int) (32 * getResources().getDisplayMetrics().density);
            adapter = new PdfPageAdapter(pdfFile, renderer.getPageCount(), Math.max(1, renderWidthPx));
            pages.setAdapter(adapter);
            renderer.close();
        } catch (Exception e) {
            Toast.makeText(this, "Unable to open this guide", Toast.LENGTH_LONG).show();
            finish();
        }
    }

    private File copyAssetToCache(String assetPath) throws IOException {
        String safeName = assetPath.replace('/', '_');
        File target = new File(getCacheDir(), safeName);
        if (target.exists() && target.length() > 0) return target;

        try (InputStream input = getAssets().open(assetPath);
             FileOutputStream output = new FileOutputStream(target)) {
            byte[] buffer = new byte[16 * 1024];
            int read;
            while ((read = input.read(buffer)) != -1) output.write(buffer, 0, read);
        }
        return target;
    }

    private PdfRenderer openRenderer(File file) throws IOException {
        ParcelFileDescriptor descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
        return new PdfRenderer(descriptor);
    }

    @Override
    protected void onDestroy() {
        if (adapter != null) adapter.shutdown();
        super.onDestroy();
    }

    private static final class PdfPageAdapter extends RecyclerView.Adapter<PdfPageAdapter.PageViewHolder> {
        private static final int PAGE_CACHE_KB = 24 * 1024;
        private final File file;
        private final int pageCount;
        private final int renderWidthPx;
        // PdfRenderer allows one open page at a time, so all page work is kept
        // on one worker and the renderer/file descriptor are reused.
        private final ExecutorService executor = Executors.newSingleThreadExecutor();
        private final android.os.Handler main = new android.os.Handler(android.os.Looper.getMainLooper());
        private final LruCache<Integer, Bitmap> pageCache = new LruCache<Integer, Bitmap>(PAGE_CACHE_KB) {
            @Override
            protected int sizeOf(Integer key, Bitmap bitmap) {
                return bitmap.getByteCount() / 1024;
            }
        };
        private ParcelFileDescriptor rendererDescriptor;
        private PdfRenderer renderer;
        private volatile boolean closed;

        PdfPageAdapter(File file, int pageCount, int renderWidthPx) {
            this.file = file;
            this.pageCount = pageCount;
            this.renderWidthPx = renderWidthPx;
        }

        @NonNull
        @Override
        public PageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new PageViewHolder(LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_pdf_page, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull PageViewHolder holder, int position) {
            if (holder.renderTask != null) holder.renderTask.cancel(true);
            holder.page.setTag(position);
            holder.page.setImageDrawable(null);
            holder.pageNumber.setText("Page " + (position + 1) + " of " + pageCount);

            Bitmap cached = pageCache.get(position);
            if (cached != null) {
                holder.page.setImageBitmap(cached);
                return;
            }

            holder.renderTask = executor.submit(() -> {
                if (closed || Thread.currentThread().isInterrupted()) return;
                Bitmap bitmap = renderPage(position);
                if (bitmap == null || closed) return;
                pageCache.put(position, bitmap);
                main.post(() -> {
                    if (!closed && Integer.valueOf(position).equals(holder.page.getTag())) {
                        holder.page.setImageBitmap(bitmap);
                    }
                });
            });
        }

        @Override
        public void onViewRecycled(@NonNull PageViewHolder holder) {
            if (holder.renderTask != null) {
                holder.renderTask.cancel(true);
                holder.renderTask = null;
            }
            holder.page.setImageDrawable(null);
            holder.page.setTag(null);
            super.onViewRecycled(holder);
        }

        private Bitmap renderPage(int position) {
            PdfRenderer.Page page = null;
            try {
                if (renderer == null) {
                    rendererDescriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
                    renderer = new PdfRenderer(rendererDescriptor);
                }
                page = renderer.openPage(position);
                float scale = Math.min(2f, renderWidthPx / (float) page.getWidth());
                int width = Math.max(1, Math.round(page.getWidth() * scale));
                int height = Math.max(1, Math.round(page.getHeight() * scale));
                Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
                bitmap.eraseColor(Color.WHITE);
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
                return bitmap;
            } catch (Exception ignored) {
                return null;
            } finally {
                if (page != null) page.close();
            }
        }

        @Override
        public int getItemCount() {
            return pageCount;
        }

        void shutdown() {
            if (closed) return;
            closed = true;
            pageCache.evictAll();
            executor.execute(() -> {
                if (renderer != null) {
                    renderer.close(); // PdfRenderer owns and closes its descriptor.
                    renderer = null;
                    rendererDescriptor = null;
                } else if (rendererDescriptor != null) {
                    try { rendererDescriptor.close(); } catch (IOException ignored) { }
                    rendererDescriptor = null;
                }
            });
            executor.shutdown();
        }

        static final class PageViewHolder extends RecyclerView.ViewHolder {
            final ImageView page;
            final TextView pageNumber;
            Future<?> renderTask;

            PageViewHolder(@NonNull View itemView) {
                super(itemView);
                page = itemView.findViewById(R.id.ivPdfPage);
                pageNumber = itemView.findViewById(R.id.tvPdfPageNumber);
            }
        }
    }
}
