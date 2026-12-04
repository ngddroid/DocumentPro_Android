package com.artifex.sonui.editor;

import android.Manifest;
import android.app.Activity;
import android.app.Dialog;
import android.app.ProgressDialog;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.DialogInterface;
import android.content.DialogInterface.OnShowListener;
import android.content.Intent;
import android.content.ClipboardManager;
import android.content.ClipData;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.graphics.Point;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.supportv1.v4.content.ContextCompat;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.AttributeSet;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.inputmethod.EditorInfo;
import java.util.Locale;
import android.view.LayoutInflater;
import android.view.View;
import android.view.View.OnClickListener;
import android.view.ViewGroup;

import com.arkay.gkinhindi.clickListener.PasswordClickListener;
import com.arkay.gkinhindi.ui.dialog.PasswordSetupDialog;
import com.arkay.gkinhindi.ui.dialog.UnsavedChangesDialog;
import com.arkay.gkinhindi.model_reader.PDFReaderModel;
import android.view.ViewTreeObserver;
import android.view.ViewTreeObserver.OnGlobalLayoutListener;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.widget.AppCompatImageView;
import androidx.appcompat.widget.AppCompatTextView;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.app.ActivityCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.artifex.solib.ConfigOptions;
import com.artifex.solib.SOBitmap;
import com.artifex.solib.SODoc;
import com.artifex.solib.SODocSaveListener;
import com.artifex.solib.SOLib;
import com.artifex.solib.SOSelectionLimits;
import com.artifex.solib.j;
import com.artifex.solib.k;
import com.artifex.solib.p;
import com.artifex.sonui.editor.NUIView.OnDoneListener;
import com.artifex.sonui.editor.SODocSession.SODocSessionLoadListener;

import com.arkay.gkinhindi.Constants;
import com.arkay.gkinhindi.R;
import com.arkay.gkinhindi.ui.activities.ViewOfficeActivity;
import com.arkay.gkinhindi.adapter_reader.ColorSelectionAdapter;

import com.arkay.gkinhindi.ui.customviews.BottomButtonView;
import com.arkay.gkinhindi.ui.customviews.EditBtn;
import com.arkay.gkinhindi.ui.dialog.GoToPageDialog;
import com.arkay.gkinhindi.ui.dialog.AppLoadingDialog;
import com.arkay.gkinhindi.clickListener.GoToPageDialogListener;
import com.arkay.gkinhindi.utils.Utils;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public class NUIDocView extends FrameLayout implements OnClickListener, DocViewHost {
    public static int OVERSIZE_MARGIN;
    private static NUIDocView mNUIDocView;
    protected TextView tvPageNumber;
    protected EditBtn btnFontUp;
    protected EditBtn btnFontDown;
    protected EditBtn btnTextBold;
    protected EditBtn btnTextItalic;
    protected EditBtn btnTextUnder;
    protected EditBtn btnTextStrikeTrough;
    protected EditBtn btnTextColor;
    protected EditBtn btnTextBg;
    protected EditBtn btnAlignLeft;
    protected EditBtn btnAlignCenter;
    protected EditBtn btnAlignRight;
    protected EditBtn btnAlignJustify;
    protected EditBtn btnListBullets;
    protected EditBtn btnListNumbers;
    protected EditBtn btnIndentDecrease;
    protected EditBtn btnIndentIncrease;
    protected EditBtn btnInsertImage;
    protected EditBtn btnInsertPhoto;
    protected EditBtn btnCut;
    protected EditBtn btnCopy;
    protected EditBtn btnPaste;
    protected BottomButtonView btnRotateTab;
    protected BottomButtonView btnEditTab;
    protected BottomButtonView btnSearchTab;
    protected BottomButtonView btnThumbnailTab;
    protected AppCompatImageView btnFullScreen;
    protected ImageView btnRedo;
    protected ImageView btnUndo;
    protected ConstraintLayout headerContainer;
    protected ConstraintLayout bottomContainer;
    protected AppCompatImageView shadowBottom;
    protected ConstraintLayout toolbarSearchContainer;
    protected ConstraintLayout toolbarContainer;
    protected ConstraintLayout toolbarEditContainer;
    // Toolbar Main
    protected TextView tvTittle;
    protected ImageView btnBack;
    protected ImageView btnPrint;
    protected ImageView btnSave;
    protected ImageView btnSaveAsPdf;
    // Toolbar Search
    private SOEditText edtSearchTextInput;
    private AppCompatImageView btnClearSearchText;
    private AppCompatTextView tvCancelSearch;
    // Toolbar Edit
    protected AppCompatImageView btnCloseEdit;
    protected TextView tvTittleEdit;
    protected ImageView btnSaveEdit;
    private LinearLayout llTextColorContainer;
    private LinearLayout llBgColorContainer;
    private AppCompatImageView btnSearchNext;
    private AppCompatImageView btnSearchPrevious;
    private InputView inputView = null;
    private ConstraintLayout bottomToolBarEdit;
    private LinearLayout bottomToolBar;
    private LinearLayout searchBackForwardContainer;

    // Floating Selection Toolbar and Magnifier Overlay for PDF, DOC, PPT
    protected CircularMagnifierView mCircularMagnifierView;
    protected View mSelectionActionToolbar;
    protected String mCurrentSelectedText = "";
    protected boolean isEditingSelection = false;

    private LinearLayout undoForwardContainer;
    private RelativeLayout fastScrollerLayout;
    private View fastScrollerThumb;
    private TextView fastScrollerBubble;
    private boolean isDraggingFastScroller = false;
    private final Handler fastScrollerHandler = new Handler(Looper.getMainLooper());
    private final Runnable hideFastScrollerRunnable = new Runnable() {
        @Override
        public void run() {
            if (!isDraggingFastScroller && fastScrollerThumb != null) {
                fastScrollerThumb.animate().alpha(0.0f).setDuration(300).start();
                if (fastScrollerBubble != null) {
                    fastScrollerBubble.setVisibility(GONE);
                }
            }
        }
    };
    protected int mPageCount;
    protected PageAdapter mAdapter;
    protected boolean mFinished = false;
    private int RS = 0;
    private final SOBitmap[] S = new SOBitmap[] { null, null };
    private boolean T = false;
    private String U = null;
    private int V = -1;
    private boolean W = false;
    OnDoneListener mDoneListener = null;
    private boolean aa = false;
    protected int pageNumber = 0;
    private k ah;
    private final ArrayList<String> ai = new ArrayList<>();

    private View mView = null;
    private int mKeyboardHeight = 0;
    private int an = 0;
    private boolean ao = false;
    private boolean ap = false;
    private Dialog progressDialog = null;
    private androidx.appcompat.app.AlertDialog mNoMoreFoundDialog = null;
    private Handler mSearchProgressHandler = new Handler(Looper.getMainLooper());
    private Runnable mSearchProgressRunnable = null;
    private int mCurrentSearchPage = -1;
    private RectF mCurrentSearchRect = null;
    private int mSearchDirection = 0; // 0: initial/idle, 1: next, -1: previous
    private boolean mIsSearching = false;
    public static final String SEARCH_COLOR_ALL = "#FFF9C4";
    public static final String SEARCH_COLOR_CURRENT = "#FFA726";
    public static final String SEARCH_COLOR_CURRENT_STROKE = "#E65100";
    private final Map<Integer, List<RectF>> mAllSearchResultRects = new ConcurrentHashMap<>();
    private String mLastSearchQuery = null;

    public List<RectF> getSearchResultRectsForPage(int page) {
        return this.mAllSearchResultRects.get(page);
    }

    public int getCurrentSearchPage() {
        return this.mCurrentSearchPage;
    }

    public RectF getCurrentSearchRect() {
        return this.mCurrentSearchRect;
    }

    public void addSearchResultRect(int page, RectF rect) {
        if (rect == null) return;
        List<RectF> list = this.mAllSearchResultRects.get(page);
        if (list == null) {
            list = new CopyOnWriteArrayList<>();
            this.mAllSearchResultRects.put(page, list);
        }
        for (RectF existing : list) {
            if (existing != null
                    && Math.abs(existing.left - rect.left) < 1.0f
                    && Math.abs(existing.top - rect.top) < 1.0f
                    && Math.abs(existing.right - rect.right) < 1.0f
                    && Math.abs(existing.bottom - rect.bottom) < 1.0f) {
                return;
            }
        }
        list.add(new RectF(rect));
    }

    private void scanPdfForSearchResults(final String query) {
        if (query == null || query.trim().isEmpty()) {
            return;
        }
        final String needle = query.trim();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    SODoc doc = NUIDocView.this.getDoc();
                    if (doc instanceof com.artifex.solib.c) {
                        com.artifex.mupdf.fitz.Document fitzDoc = ((com.artifex.solib.c) doc).e();
                        if (fitzDoc != null) {
                            int pageCount = fitzDoc.countPages();
                            for (int p = 0; p < pageCount; p++) {
                                if (NUIDocView.this.mLastSearchQuery == null
                                        || !needle.equalsIgnoreCase(NUIDocView.this.mLastSearchQuery)) {
                                    break;
                                }
                                com.artifex.mupdf.fitz.Page fitzPage = fitzDoc.loadPage(p);
                                if (fitzPage != null) {
                                    com.artifex.mupdf.fitz.Quad[] quads = fitzPage.search(needle);
                                    if (quads != null && quads.length > 0) {
                                        List<RectF> list = NUIDocView.this.mAllSearchResultRects.get(p);
                                        if (list == null) {
                                            list = new CopyOnWriteArrayList<>();
                                            NUIDocView.this.mAllSearchResultRects.put(p, list);
                                        }
                                        for (com.artifex.mupdf.fitz.Quad q : quads) {
                                            if (q != null) {
                                                com.artifex.mupdf.fitz.Rect r = q.toRect();
                                                if (r != null) {
                                                    RectF rectF = new RectF(r.x0, r.y0, r.x1, r.y1);
                                                    boolean exists = false;
                                                    for (RectF existing : list) {
                                                        if (existing != null
                                                                && Math.abs(existing.left - rectF.left) < 1.0f
                                                                && Math.abs(existing.top - rectF.top) < 1.0f) {
                                                            exists = true;
                                                            break;
                                                        }
                                                    }
                                                    if (!exists) {
                                                        list.add(rectF);
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    fitzPage.destroy();
                                }
                            }
                            NUIDocView.this.post(new Runnable() {
                                @Override
                                public void run() {
                                    NUIDocView.this.triggerRender();
                                }
                            });
                        }
                    }
                } catch (Throwable t) {
                    t.printStackTrace();
                }
            }
        }).start();
    }
    private Handler mSearchTimeoutHandler = new Handler(Looper.getMainLooper());
    private Runnable mSearchTimeoutRunnable = new Runnable() {
        @Override
        public void run() {
            NUIDocView.this.mIsSearching = false;
            SODoc doc = NUIDocView.this.getDoc();
            if (doc != null && doc.p()) {
                doc.cancelSearch();
            }
            NUIDocView.this.v();
        }
    };
    private Runnable mRunnable = null;
    private boolean au = false;
    // private Toast mToast;
    private boolean aw = false;
    private boolean c = false;
    private Boolean e;
    private SOFileState mSOFileState;
    private SOFileDatabase mSoFileDatabase;
    private AppLoadingDialog mProgressDialog;
    private long mShowDialogTime = 0L;
    private DocView mDocView;
    private DocListPagesView mDocListPageViews;
    private String k;
    protected boolean keyboardShown = false;
    private String l;
    private p m = null;
    protected ConfigOptions mConfigOptions = null;
    protected boolean mIsSession = false;
    protected SODocSession mSession;
    protected Uri mStartUri = null;
    protected SOFileState mState = null;
    protected SODataLeakHandlers n;
    protected boolean mIsSaving = false;
    private boolean mIsSaved = false;

    public void setDocSaved(boolean saved) {
        this.mIsSaved = saved;
    }

    public boolean isDocSaved() {
        return this.mIsSaved;
    }
    private boolean isFullScreen = true;

    protected boolean mIsAddTextMode = false;

    public boolean getIsAddTextMode() {
        return mIsAddTextMode;
    }

    public void setIsAddTextMode(boolean var1) {
        mIsAddTextMode = var1;
    }

    public NUIDocView(Context context) {
        super(context);
        this.init(context);
    }

    public NUIDocView(Context context, AttributeSet var2) {
        super(context, var2);
        this.init(context);
    }

    public NUIDocView(Context context, AttributeSet var2, int var3) {
        super(context, var2, var3);
        this.init(context);
    }

    private void a() {
        int height = this.mView.getHeight();
        int var2 = height * 15 / 100;
        Rect var3 = new Rect();
        this.mView.getWindowVisibleDisplayFrame(var3);
        this.mKeyboardHeight = height - var3.bottom;
        Resources var4 = this.getContext().getResources();
        height = var4.getIdentifier("config_showNavigationBar", "bool", "android");
        if (height > 0 && var4.getBoolean(height) || Utilities.isEmulator()) {
            height = var4.getIdentifier("navigation_bar_height", "dimen", "android");
            if (height > 0) {
                height = var4.getDimensionPixelSize(height);
            } else {
                height = 0;
            }
            this.mKeyboardHeight -= height;
        }
        if (this.mKeyboardHeight >= var2) {
            if (!this.keyboardShown) {
                this.onShowKeyboard(true);
            }
        } else {
            this.mKeyboardHeight = 0;
            if (this.keyboardShown) {
                this.onShowKeyboard(false);
            }
        }
    }

    private void init(Context context) {
        this.mView = ((Activity) this.getContext()).getWindow().getDecorView();
        com.artifex.solib.a.a(context);
        this.V = context.getResources().getConfiguration().keyboard;
        this.mConfigOptions = ConfigOptions.a();
    }

    public void forceReload() {
        this.au = true;
    }

    private void setEnableButton(View view, boolean var2) {
        view.setEnabled(var2);
        if (view instanceof ViewGroup) {
            ViewGroup var5 = (ViewGroup) view;
            for (int var3 = 0; var3 < var5.getChildCount(); ++var3) {
                View var4 = var5.getChildAt(var3);
                if (var4 != this.btnBack) {
                    this.setEnableButton(var4, var2);
                }
            }
        }
    }

    static int[] buildBitmapAllocationCandidates(int maxScreenDimension) {
        if (maxScreenDimension <= 0) {
            return new int[0];
        }
        int oversized = Math.max(1, maxScreenDimension * 120 / 100);
        int normal = Math.max(1, maxScreenDimension);
        int eighty = Math.max(1, maxScreenDimension * 80 / 100);
        int sixtyFive = Math.max(1, maxScreenDimension * 65 / 100);
        int fifty = Math.max(1, maxScreenDimension * 50 / 100);
        int thirtyFive = Math.max(1, maxScreenDimension * 35 / 100);
        return new int[] { oversized, normal, eighty, sixtyFive, fifty, thirtyFive };
    }

    static int computeOversizeMargin(int allocatedDimension, int maxScreenDimension) {
        return Math.max(0, (allocatedDimension - maxScreenDimension) / 2);
    }

    private void reclaimMemoryBeforeRetry() {
        this.q();
        Context ctx = this.getContext();
        if (ctx != null && android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) {
            try {
                com.bumptech.glide.Glide.get(ctx.getApplicationContext()).clearMemory();
            } catch (Exception ignored) {}
        }
        System.gc();
    }

    private boolean tryAllocateRenderBitmaps(int dimension) {
        for (int i = 0; i < this.S.length; ++i) {
            this.S[i] = this.ah.a(dimension, dimension);
            if (this.S[i] == null || this.S[i].a() == null) {
                return false;
            }
        }
        return true;
    }

    private void a(String var1) {
        Activity hostActivity = this.activity();
        if (hostActivity == null || this.mFinished) {
            return;
        }
        this.ah = com.artifex.solib.k.a(hostActivity, var1);
        if (this.ah == null) {
            return;
        }
        // Release any previously allocated render buffers before allocating a fresh pair.
        this.q();

        Point realSize = Utilities.getRealScreenSize(hostActivity);
        int maxScreenDimension = Math.max(realSize.x, realSize.y);
        int[] candidates = buildBitmapAllocationCandidates(maxScreenDimension);
        for (int i = 0; i < candidates.length; i++) {
            int candidateDim = candidates[i];
            try {
                if (tryAllocateRenderBitmaps(candidateDim)) {
                    OVERSIZE_MARGIN = computeOversizeMargin(candidateDim, maxScreenDimension);
                    return;
                }
                reclaimMemoryBeforeRetry();
            } catch (OutOfMemoryError oom) {
                Log.w("NUIDocView", "OOM allocating render bitmaps at " + candidateDim + "px, retrying smaller", oom);
                reclaimMemoryBeforeRetry();
            }
        }
        OVERSIZE_MARGIN = 0;
        Log.e("NUIDocView", "Failed to allocate render bitmaps after memory fallback");
    }

    private void a(final boolean var1) {
        if (this.n != null) {
            this.preSaveQuestion(new Runnable() {
                public void run() {
                    String var1x;
                    try {
                        var1x = NUIDocView.this.mSOFileState.getUserPath();
                    } catch (UnsupportedOperationException var7) {
                        return;
                    }

                    String var2 = var1x;
                    if (var1x == null) {
                        try {
                            var2 = NUIDocView.this.mSOFileState.getOpenedPath();
                        } catch (UnsupportedOperationException var6) {
                            return;
                        }
                    }

                    try {
                        File var8 = new File(var2);
                        SODataLeakHandlers var9 = NUIDocView.this.n;
                        var1x = var8.getName();
                        SODoc var3 = NUIDocView.this.mSession.getDoc();
                        SOSaveAsComplete var4 = new SOSaveAsComplete() {
                            public void onComplete(int var1x, String var2) {
                                if (var1x == 0) {
                                    NUIDocView.this.mIsSaving = true;
                                    NUIDocView.this.setDocSaved(true);
                                    NUIDocView.this.setFooterText(var2);
                                    NUIDocView.this.mSOFileState.setUserPath(var2);
                                    if (var1) {
                                        NUIDocView.this.mIsSaving = true;
                                        NUIDocView.this.prefinish();
                                    }

                                    if (NUIDocView.this.mFinished) {
                                        return;
                                    }
                                    NUIDocView.this.mSOFileState.setHasChanges(false);
                                    NUIDocView.this.onSelectionChanged();
                                    NUIDocView.this.reloadFile();

                                } else {
                                    NUIDocView.this.mSOFileState.setUserPath(null);
                                }

                                NUIDocView.this.T = NUIDocView.this.mSOFileState.isTemplate();
                            }
                        };
                        var9.saveAsHandler(var1x, var3, var4);
                    } catch (UnsupportedOperationException var5) {
                        var5.printStackTrace();
                    }
                }
            }, new Runnable() {
                public void run() {
                }
            });
        } else {
            throw new UnsupportedOperationException();
        }
    }

    private void setDisableClick() {
        this.setEnableButton(this, false);
    }

    private void c() {
        this.c = false;
        final ViewGroup var1 = (ViewGroup) ((LayoutInflater) this.getContext()
                .getSystemService(Context.LAYOUT_INFLATER_SERVICE)).inflate(this.getLayoutId(), null);
        this.getViewTreeObserver().addOnGlobalLayoutListener(new OnGlobalLayoutListener() {
            public void onGlobalLayout() {
                NUIDocView.this.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                if (!NUIDocView.this.c) {
                    NUIDocView.this.mConfigOptions.b();
                    NUIDocView.this.afterFirstLayoutComplete();
                    NUIDocView.this.c = true;
                }

            }
        });
        this.addView(var1);
    }

    public static NUIDocView currentNUIDocView() {
        return mNUIDocView;
    }

    private void d() {
        label66: {
            String var14;
            label55: {
                label54: {
                    label53: {
                        label52: {
                            j var1;
                            try {
                                com.artifex.solib.k.b(this.activity());
                                var1 = SOLib.e();
                            } catch (ExceptionInInitializerError var10) {
                                break label54;
                            } catch (LinkageError var11) {
                                break label53;
                            } catch (SecurityException var12) {
                                break label52;
                            } catch (Exception var13) {
                                break label66;
                            }

                            if (var1 != null) {
                                try {
                                    var1.a(this.activity());
                                    return;
                                } catch (ExceptionInInitializerError var2) {
                                    break label54;
                                } catch (LinkageError var3) {
                                    break label53;
                                } catch (SecurityException var4) {
                                    var4.printStackTrace();
                                } catch (Exception var5) {
                                    break label66;
                                }
                            } else {
                                try {
                                    throw new ClassNotFoundException();
                                } catch (ExceptionInInitializerError var6) {
                                    break label54;
                                } catch (LinkageError var7) {
                                    break label53;
                                } catch (SecurityException var8) {
                                    var8.printStackTrace();
                                } catch (ClassNotFoundException var9) {
                                    break label66;
                                }
                            }
                        }

                        var14 = String.format("initClipboardHandler() experienced unexpected exception [%s]",
                                "SecurityException");
                        break label55;
                    }

                    var14 = String.format("initClipboardHandler() experienced unexpected exception [%s]",
                            "LinkageError");
                    break label55;
                }

                var14 = String.format("initClipboardHandler() experienced unexpected exception [%s]",
                        "ExceptionInInitializerError");
            }

            Log.e("NUIDocView", var14);
            return;
        }

        Log.i("NUIDocView", "initClipboardHandler implementation unavailable");
    }

    private void e() {
        String var17;
        label78: {
            label67: {
                label66: {
                    label65: {
                        label64: {
                            label63: {
                                {
                                    SODataLeakHandlers var1;
                                    try {
                                        var1 = Utilities.getDataLeakHandlers();
                                        this.n = var1;
                                    } catch (ExceptionInInitializerError var12) {
                                        break label66;
                                    } catch (LinkageError var13) {
                                        break label65;
                                    } catch (SecurityException var14) {
                                        break label64;
                                    } catch (Exception var15) {
                                        break label63;
                                    }

                                    if (var1 != null) {
                                        try {
                                            var1.initDataLeakHandlers(this.activity());
                                            return;
                                        } catch (ExceptionInInitializerError var2) {
                                            break label66;
                                        } catch (LinkageError var3) {
                                            break label65;
                                        } catch (SecurityException var4) {
                                            break label64;
                                        } catch (IOException var6) {
                                            var6.printStackTrace();
                                        }
                                    } else {
                                        try {
                                            throw new ClassNotFoundException();
                                        } catch (ExceptionInInitializerError var7) {
                                            break label66;
                                        } catch (LinkageError var8) {
                                            break label65;
                                        } catch (SecurityException var9) {
                                            break label64;
                                        } catch (ClassNotFoundException var10) {
                                            break label63;
                                        } catch (Exception var11) {
                                            var11.printStackTrace();
                                        }
                                    }
                                }

                                var17 = "DataLeakHandlers IOException";
                                break label78;
                            }

                            var17 = "DataLeakHandlers implementation unavailable";
                            break label78;
                        }

                        var17 = String.format("setDataLeakHandlers() experienced unexpected exception [%s]",
                                "SecurityException");
                        break label67;
                    }

                    var17 = String.format("setDataLeakHandlers() experienced unexpected exception [%s]",
                            "LinkageError");
                    break label67;
                }

                var17 = String.format("setDataLeakHandlers() experienced unexpected exception [%s]",
                        "ExceptionInInitializerError");
            }

            Log.e("NUIDocView", var17);
            return;
        }

        Log.i("NUIDocView", var17);
    }

    private void f() {
        Point var1 = Utilities.getRealScreenSize(this.activity());
        byte var2;
        if (var1.x > var1.y) {
            var2 = 2;
        } else {
            var2 = 1;
        }

        label18: {
            if (!this.ao) {
                int var3 = this.an;
                if (var2 == var3 || var3 == 0) {
                    break label18;
                }
            }

            this.onOrientationChange();
        }

        this.ao = false;
        this.an = var2;
    }

    private void g() {
        this.mDocView.requestLayout();
        if (this.usePagesView() && this.isPageListVisible()) {
            this.mDocListPageViews.requestLayout();
        }

    }

    private void h() {
        Utilities.hideKeyboard(this.getContext());
    }

    private void showProgressDialog() {
        if (this.mProgressDialog != null && this.mProgressDialog.isShowing()) {
            return;
        }
        mShowDialogTime = System.currentTimeMillis();
        this.mProgressDialog = new AppLoadingDialog(this.getContext());
        Window window5 = this.mProgressDialog.getWindow();
        assert window5 != null;
        mProgressDialog.getWindow().setBackgroundDrawable(new ColorDrawable(android.graphics.Color.TRANSPARENT));
        window5.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        this.mProgressDialog.show();
    }

    private void dismissProgressDialog() {
        try {
            if (this.mProgressDialog != null && this.mProgressDialog.isShowing()) {
                long elapsed = System.currentTimeMillis() - mShowDialogTime;
                long remaining = 2000L - elapsed;
                if (remaining > 0) {
                    final AppLoadingDialog dialogToDismiss = this.mProgressDialog;
                    this.mProgressDialog = null;
                    new Handler(android.os.Looper.getMainLooper()).postDelayed(new Runnable() {
                        @Override
                        public void run() {
                            try {
                                if (dialogToDismiss.isShowing()) {
                                    dialogToDismiss.dismiss();
                                }
                            } catch (Exception e) {
                                e.printStackTrace();
                            }
                        }
                    }, remaining);
                } else {
                    this.mProgressDialog.dismiss();
                    this.mProgressDialog = null;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void handlePasswordError() {
        final Activity activity = activity();
        if (activity == null)
            return;

        final PasswordSetupDialog[] dialogHolder = new PasswordSetupDialog[1];
        dialogHolder[0] = new PasswordSetupDialog(activity, new PasswordClickListener() {
            @Override
            public void onOkClickListener(String password) {
                PDFReaderModel pdfModel = new PDFReaderModel();
                pdfModel.setAbsolutePath_PDFModel(l);
                pdfModel.setName_PDFModel(new File(l).getName());

                try {
                    PDFReaderModel unlockedModel = Utils.unlockPdfFile(pdfModel, password);
                    if (unlockedModel != null) {
                        if (dialogHolder[0] != null) dialogHolder[0].dismiss();
                        String newPath = unlockedModel.getAbsolutePath_PDFModel();
                        // Pre-copy to cache so SDK can open without permission issues
                        File cachedUnlocked = Utils.copyToCache(activity, new File(newPath));
                        Intent intent = new Intent(activity, activity.getClass());
                        intent.setData(Uri.fromFile(cachedUnlocked));
                        intent.putExtra(Constants.EXTRA_SELECTED_FILE_URI, newPath);
                        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                        activity.startActivity(intent);
                        activity.finish();
                    } else {
                        if (dialogHolder[0] != null) dialogHolder[0].showError(activity.getString(R.string.pwd_error));
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                    if (dialogHolder[0] != null) dialogHolder[0].showError(activity.getString(R.string.pwd_error));
                }
            }
        });
        dialogHolder[0].setDialogMode(true);
        Window window = dialogHolder[0].getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(android.graphics.Color.TRANSPARENT));
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        dialogHolder[0].show();
    }

    private void startSearchTimeout() {
        if (this.mSearchTimeoutHandler != null) {
            this.mSearchTimeoutHandler.removeCallbacks(this.mSearchTimeoutRunnable);
            this.mSearchTimeoutHandler.postDelayed(this.mSearchTimeoutRunnable, 6000L);
        }
    }

    private void stopSearchTimeout() {
        if (this.mSearchTimeoutHandler != null) {
            this.mSearchTimeoutHandler.removeCallbacks(this.mSearchTimeoutRunnable);
        }
    }

    private boolean isSameRect(RectF r1, RectF r2) {
        if (r1 == null && r2 == null) return true;
        if (r1 == null || r2 == null) return false;
        return Math.abs(r1.left - r2.left) < 1.0f &&
               Math.abs(r1.top - r2.top) < 1.0f &&
               Math.abs(r1.right - r2.right) < 1.0f &&
               Math.abs(r1.bottom - r2.bottom) < 1.0f;
    }

    private int comparePositions(int page1, RectF r1, int page2, RectF r2) {
        if (page1 != page2) {
            return Integer.compare(page1, page2);
        }
        if (r1 == null || r2 == null) {
            return 0;
        }
        if (isSameRect(r1, r2)) {
            return 0;
        }
        if (Math.abs(r1.top - r2.top) > 5.0f) {
            return Float.compare(r1.top, r2.top);
        }
        return Float.compare(r1.left, r2.left);
    }

    private void navigateToMatch(final int var1, final RectF var2) {
        if (this.mNoMoreFoundDialog != null) {
            try {
                this.mNoMoreFoundDialog.dismiss();
            } catch (Exception ignored) {}
            this.mNoMoreFoundDialog = null;
        }
        SODoc doc = this.getDoc();
        if (doc != null) {
            doc.setSelectionBackgroundColor(SEARCH_COLOR_CURRENT);
        }
        if (var2 != null) {
            this.addSearchResultRect(var1, var2);
        }
        if (this.getDocView() != null) {
            final DocView docView = this.getDocView();
            docView.onSelectionChanged();
            this.onSelectionChanged();

            if (var2 != null) {
                if (docView.getMostVisiblePage() != var1) {
                    docView.scrollToPage(var1, false);
                    docView.post(new Runnable() {
                        @Override
                        public void run() {
                            docView.scrollBoxIntoView(var1, var2, true);
                            docView.onSelectionChanged();
                            NUIDocView.this.triggerRender();
                            NUIDocView.this.updateFastScrollerPosition();
                            NUIDocView.this.setPageNumberText();

                            docView.postDelayed(new Runnable() {
                                @Override
                                public void run() {
                                    docView.onSelectionChanged();
                                    NUIDocView.this.triggerRender();
                                    NUIDocView.this.updateFastScrollerPosition();
                                }
                            }, 450L);
                        }
                    });
                } else {
                    docView.scrollBoxIntoView(var1, var2, true);
                    docView.onSelectionChanged();
                    this.triggerRender();
                    this.updateFastScrollerPosition();
                    this.setPageNumberText();

                    docView.postDelayed(new Runnable() {
                        @Override
                        public void run() {
                            docView.onSelectionChanged();
                            NUIDocView.this.triggerRender();
                            NUIDocView.this.updateFastScrollerPosition();
                        }
                    }, 450L);
                }
            } else {
                docView.scrollToPage(var1, true);
                docView.onSelectionChanged();
                this.triggerRender();
                this.updateFastScrollerPosition();
                this.setPageNumberText();
            }
        }
    }

    private void showNoMoreResultsDialog(final int nextVar1, final RectF nextVar2, final boolean isSingleResult) {
        Activity act = this.activity();
        if (act == null || act.isFinishing() || act.isDestroyed()) {
            return;
        }
        if (this.mNoMoreFoundDialog != null && this.mNoMoreFoundDialog.isShowing()) {
            return;
        }
        try {
            androidx.appcompat.app.AlertDialog.Builder builder =
                    new androidx.appcompat.app.AlertDialog.Builder(act);

            if (this.mCurrentSearchPage == -1 && nextVar1 == -1) {
                builder.setTitle(R.string.editor_no_more_found);
                builder.setMessage(R.string.message_text_not_found);
                builder.setPositiveButton(android.R.string.ok, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        dialog.dismiss();
                    }
                });
            } else {
                builder.setTitle(R.string.editor_no_more_found);
                builder.setMessage(R.string.editor_keep_searching);
                builder.setPositiveButton(R.string.editor_continue, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        dialog.dismiss();
                        if (nextVar1 != -1 && nextVar2 != null) {
                            NUIDocView.this.mCurrentSearchPage = nextVar1;
                            NUIDocView.this.mCurrentSearchRect = new RectF(nextVar2);
                            NUIDocView.this.navigateToMatch(nextVar1, nextVar2);
                        } else if (nextVar1 == -1) {
                            NUIDocView.this.mCurrentSearchPage = -1;
                            NUIDocView.this.mCurrentSearchRect = null;
                            SODoc doc = NUIDocView.this.getDoc();
                            if (doc != null) {
                                doc.a(0, 0.0F, 0.0F);
                                NUIDocView.this.searchText();
                            }
                        }
                    }
                });
                builder.setNegativeButton(R.string.editor_stop, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        dialog.dismiss();
                    }
                });
            }
            builder.setCancelable(true);
            builder.setOnDismissListener(new DialogInterface.OnDismissListener() {
                @Override
                public void onDismiss(DialogInterface dialog) {
                    NUIDocView.this.mNoMoreFoundDialog = null;
                }
            });
            this.mNoMoreFoundDialog = builder.create();
            this.mNoMoreFoundDialog.show();
        } catch (Throwable t) {
            t.printStackTrace();
        }
    }

    private void k() {
        if (this.m == null) {
            this.m = new p() {
                public void a() {
                    android.util.Log.d("SEARCH_DEBUG", "No more results found callback 'a()' triggered");
                    final Activity act = NUIDocView.this.activity();
                    if (act != null) {
                        act.runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                NUIDocView.this.stopSearchTimeout();
                                NUIDocView.this.mIsSearching = false;
                                NUIDocView.this.v();
                                NUIDocView.this.showNoMoreResultsDialog(-1, null, false);
                            }
                        });
                    }
                }

                public void a(int var1) {
                }

                public void a(final int var1, final RectF var2) {
                    android.util.Log.d("SEARCH_DEBUG", "onFoundText reached. Page: " + var1 + ", Rect: " + var2);
                    final Activity act = NUIDocView.this.activity();
                    if (act != null) {
                        act.runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                NUIDocView.this.stopSearchTimeout();
                                NUIDocView.this.mIsSearching = false;
                                NUIDocView.this.v();

                                boolean isSingleResult = false;
                                boolean isWrapAround = false;

                                if (NUIDocView.this.mCurrentSearchPage != -1 && NUIDocView.this.mCurrentSearchRect != null) {
                                    int cmp = NUIDocView.this.comparePositions(var1, var2,
                                            NUIDocView.this.mCurrentSearchPage, NUIDocView.this.mCurrentSearchRect);
                                    if (cmp == 0) {
                                        isSingleResult = true;
                                    } else if (NUIDocView.this.mSearchDirection == 1 && cmp < 0) {
                                        isWrapAround = true;
                                    } else if (NUIDocView.this.mSearchDirection == -1 && cmp > 0) {
                                        isWrapAround = true;
                                    }
                                }

                                if (isSingleResult || isWrapAround) {
                                    android.util.Log.d("SEARCH_DEBUG", "Alert triggered: isSingleResult=" + isSingleResult + ", isWrapAround=" + isWrapAround);
                                    NUIDocView.this.showNoMoreResultsDialog(var1, var2, isSingleResult);
                                    return;
                                }

                                NUIDocView.this.mCurrentSearchPage = var1;
                                NUIDocView.this.mCurrentSearchRect = var2 != null ? new RectF(var2) : null;
                                if (var2 != null) {
                                    NUIDocView.this.addSearchResultRect(var1, var2);
                                }
                                NUIDocView.this.navigateToMatch(var1, var2);
                            }
                        });
                    }
                }

                public boolean b() {
                    NUIDocView.this.stopSearchTimeout();
                    NUIDocView.this.mIsSearching = false;
                    NUIDocView.this.searchText();
                    return true;
                }

                public boolean c() {
                    NUIDocView.this.stopSearchTimeout();
                    NUIDocView.this.mIsSearching = false;
                    NUIDocView.this.searchText();
                    return true;
                }

                public void d() {
                    NUIDocView.this.stopSearchTimeout();
                    NUIDocView.this.mIsSearching = false;
                    NUIDocView.this.v();
                }

                public void e() {
                    NUIDocView.this.stopSearchTimeout();
                    NUIDocView.this.mIsSearching = false;
                    NUIDocView.this.v();
                }
            };
            if (this.mSession != null && this.mSession.getDoc() != null) {
                this.mSession.getDoc().a(this.m);
            }
        }

        if (this.mSession != null && this.mSession.getDoc() != null) {
            this.mSession.getDoc().c(false);
        }
    }

    private void n() {
        if (this.btnListNumbers.isSelected()) {
            this.mSession.getDoc().B();
        } else if (this.btnListBullets.isSelected()) {
            this.mSession.getDoc().C();
        } else {
            this.mSession.getDoc().A();
        }

    }

    private boolean o() {
        int[] var1 = this.mSession.getDoc().getIndentationLevel();
        return var1 != null && var1[0] < var1[1];
    }

    private boolean p() {
        int[] var1 = this.mSession.getDoc().getIndentationLevel();
        return var1 != null && var1[0] > 0;
    }

    private void q() {
        DocView var1 = this.mDocView;
        if (var1 != null) {
            var1.releaseBitmaps();
        }

        if (this.usePagesView()) {
            DocListPagesView var3 = this.mDocListPageViews;
            if (var3 != null) {
                var3.releaseBitmaps();
            }
        }

        int var2 = 0;

        while (true) {
            SOBitmap[] var4 = this.S;
            if (var2 >= var4.length) {
                return;
            }

            if (var4[var2] != null) {
                if (var4[var2].a() != null && !var4[var2].a().isRecycled()) {
                    var4[var2].a().recycle();
                }
                this.S[var2] = null;
            }

            ++var2;
        }
    }

    private void s() {
        DocView var1 = this.mDocView;
        if (var1 != null) {
            var1.setBitmaps(this.S);
        }

        if (this.usePagesView()) {
            DocListPagesView var2 = this.mDocListPageViews;
            if (var2 != null) {
                var2.setBitmaps(this.S);
            }
        }

    }

    private void setFooterText(String var1) {
        if (var1 != null && !var1.isEmpty()) {
            String var2 = (new File(var1)).getName();
            if (!var2.isEmpty()) {
                if (this.tvTittle != null) this.tvTittle.setText(var2);
                if (this.tvTittleEdit != null) this.tvTittleEdit.setText(var2);
            } else {
                if (this.tvTittle != null) this.tvTittle.setText(var1);
                if (this.tvTittleEdit != null) this.tvTittleEdit.setText(var1);
            }
        }

    }

    private void setupForDocType(String var1) {
        this.a(var1);
        this.s();
    }

    private void searchText() {
        if (this.edtSearchTextInput == null || this.edtSearchTextInput.getText() == null) {
            this.mIsSearching = false;
            this.stopSearchTimeout();
            return;
        }
        String var1 = this.edtSearchTextInput.getText().toString().trim();
        if (var1.isEmpty()) {
            this.mIsSearching = false;
            this.stopSearchTimeout();
            return;
        }
        android.util.Log.d("SEARCH_DEBUG", "searchText() called for: " + var1);
        Utilities.hideKeyboard(this.getContext());

        SODoc var2 = this.getDoc();
        if (var2 == null) {
            this.mIsSearching = false;
            this.stopSearchTimeout();
            return;
        }

        if (this.mLastSearchQuery == null || !this.mLastSearchQuery.equalsIgnoreCase(var1)) {
            this.mLastSearchQuery = var1;
            this.mAllSearchResultRects.clear();
            this.scanPdfForSearchResults(var1);
        }

        if (this.m == null) {
            this.k();
        }

        if (var2.p()) {
            var2.cancelSearch();
        }

        this.u();
        var2.setSelectionBackgroundColor(SEARCH_COLOR_CURRENT);
        var2.b(var1);
        var2.q();
    }

    public void clearSearchResultHighlight() {
        final Activity act = this.activity();
        if (act != null) {
            act.runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    NUIDocView.this.mCurrentSearchPage = -1;
                    NUIDocView.this.mCurrentSearchRect = null;
                    NUIDocView.this.mSearchDirection = 0;
                    NUIDocView.this.mIsSearching = false;
                    NUIDocView.this.mLastSearchQuery = null;
                    NUIDocView.this.mAllSearchResultRects.clear();
                    NUIDocView.this.stopSearchTimeout();
                    if (NUIDocView.this.mNoMoreFoundDialog != null) {
                        try {
                            NUIDocView.this.mNoMoreFoundDialog.dismiss();
                        } catch (Exception ignored) {}
                        NUIDocView.this.mNoMoreFoundDialog = null;
                    }
                    SODoc doc = NUIDocView.this.getDoc();
                    if (doc != null) {
                        if (doc.p()) {
                            doc.cancelSearch();
                        }
                        doc.clearSelection();
                    }
                    if (NUIDocView.this.getDocView() != null) {
                        NUIDocView.this.getDocView().onSelectionChanged();
                    }
                    NUIDocView.this.onSelectionChanged();
                    NUIDocView.this.triggerRender();
                }
            });
        }
    }

    private void u() {
        if (this.progressDialog == null && this.mSearchProgressRunnable == null) {
            this.mSearchProgressRunnable = new Runnable() {
                public void run() {
                    SODoc var1 = NUIDocView.this.getDoc();
                    if (var1 != null && NUIDocView.this.progressDialog == null && var1.p()) {
                        Activity act = NUIDocView.this.activity();
                        if (act == null || act.isFinishing()) {
                            return;
                        }
                        try {
                            AppLoadingDialog dialog = new AppLoadingDialog(act);
                            String var2 = NUIDocView.this.getResources().getString(R.string.editor_searching) + "...";
                            dialog.setMessage(var2);
                            dialog.setCancelable(true);
                            dialog.setOnCancelListener(new DialogInterface.OnCancelListener() {
                                @Override
                                public void onCancel(DialogInterface d) {
                                    if (NUIDocView.this.getDoc() != null) {
                                        NUIDocView.this.getDoc().cancelSearch();
                                    }
                                }
                            });
                            NUIDocView.this.progressDialog = dialog;
                            dialog.show();
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }
                }
            };
            this.mSearchProgressHandler.postDelayed(this.mSearchProgressRunnable, 1000L);
        }
    }

    private void v() {
        if (this.mSearchProgressRunnable != null) {
            this.mSearchProgressHandler.removeCallbacks(this.mSearchProgressRunnable);
            this.mSearchProgressRunnable = null;
        }
        if (this.progressDialog != null) {
            try {
                this.progressDialog.dismiss();
            } catch (Exception e) {
                e.printStackTrace();
            }
            this.progressDialog = null;
        }
    }

    private void w() {
        DocView var1 = this.getDocView();
        var1.smoothScrollBy(0, var1.getHeight() * 9 / 10, 400);
    }

    private void x() {
        DocView var1 = this.getDocView();
        var1.smoothScrollBy(0, -var1.getHeight() * 9 / 10, 400);
    }

    private void y() {
        DocView var1 = this.getDocView();
        var1.smoothScrollBy(0, var1.getHeight() / 20, 100);
    }

    private void z() {
        DocView var1 = this.getDocView();
        var1.smoothScrollBy(0, -var1.getHeight() / 20, 100);
    }

    protected Activity activity() {
        Context context = this.getContext();
        while (context instanceof ContextWrapper) {
            if (context instanceof Activity) {
                return (Activity) context;
            }
            context = ((ContextWrapper) context).getBaseContext();
        }
        return null;
    }

    public void addDeleteOnClose(String var1) {
        this.ai.add(var1);
    }

    protected void afterFirstLayoutComplete() {

        this.mFinished = false;
        if (this.mConfigOptions.r()) {
            SOFileDatabase.init(this.activity());
        }
        this.createEditButtons();
        this.createEditButtons2();
        this.createInsertButtons();
        this.createRecyclerColor();

        this.btnBack = (ImageView) this.createToolbarButton(R.id.img_back);
        this.btnUndo = (ImageView) this.createToolbarButton(R.id.img_undo);
        this.btnRedo = (ImageView) this.createToolbarButton(R.id.img_redo);
        this.btnFullScreen = (AppCompatImageView) this.createToolbarButton(R.id.btn_full_screen);
        if (this.btnFullScreen != null) {
            this.btnFullScreen.setVisibility(GONE);
        }

        this.tvPageNumber = this.findViewById(R.id.footer_page_text);
        if (this.tvPageNumber != null) {
            this.tvPageNumber.setVisibility(GONE);
        }

        this.headerContainer = this.findViewById(R.id.header);
        this.bottomContainer = this.findViewById(R.id.bottom_container);
        this.shadowBottom = this.findViewById(R.id.shadow_bottom);

        this.btnCloseEdit = (AppCompatImageView) this.createToolbarButton(R.id.iv_exit_edit);

        this.bottomToolBar = this.findViewById(R.id.bottomToolBar);
        this.bottomToolBarEdit = this.findViewById(R.id.bottomEditToolBar);

        this.btnRotateTab = (BottomButtonView) this.createToolbarButton(R.id.btnRotateTab);
        this.btnEditTab = (BottomButtonView) this.createToolbarButton(R.id.btnEditTab);
        this.btnSearchTab = (BottomButtonView) this.createToolbarButton(R.id.btnSearchTab);
        this.btnThumbnailTab = (BottomButtonView) this.createToolbarButton(R.id.btnThumbnailTab);

        this.toolbarSearchContainer = this.findViewById(R.id.search_container);
        this.toolbarContainer = this.findViewById(R.id.toolbar_container);
        this.toolbarEditContainer = this.findViewById(R.id.cl_toolbar_edit);
        this.searchBackForwardContainer = this.findViewById(R.id.ll_search_back_forward);

        this.undoForwardContainer = this.findViewById(R.id.doUndoLayout);
        this.btnClearSearchText = (AppCompatImageView) this.createToolbarButton(R.id.iv_clear);
        this.tvCancelSearch = (AppCompatTextView) this.createToolbarButton(R.id.tv_back);

        this.btnSearchNext = (AppCompatImageView) this.createToolbarButton(R.id.btn_search_forward);
        this.btnSearchPrevious = (AppCompatImageView) this.createToolbarButton(R.id.btn_search_back);

        if (!this.mConfigOptions.c()) {
            if (this.btnUndo != null) {
                this.btnUndo.setVisibility(VISIBLE);
            }

            if (this.btnRedo != null) {
                this.btnRedo.setVisibility(VISIBLE);
            }
        }

        this.edtSearchTextInput = this.findViewById(R.id.et_search_text);
        this.tvPageNumber = this.findViewById(R.id.footer_page_text);

        if (this.tvPageNumber != null) {
            this.tvPageNumber.setOnClickListener(new OnClickListener() {
                @Override
                public void onClick(View v) {
                    GoToPageDialog dialog = new GoToPageDialog(getContext(), new GoToPageDialogListener() {
                        @Override
                        public void onPageNum(int pageNumber) {
                            goToPage(pageNumber);
                        }
                    }, getPageCount());
                    Window window = dialog.getWindow();
                    if (window != null) {
                        dialog.getWindow().setBackgroundDrawable(new ColorDrawable(android.graphics.Color.TRANSPARENT));
                        window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    }
                    dialog.show();
                }
            });
        }
        if (this.edtSearchTextInput != null) {
            this.edtSearchTextInput.setOnEditorActionListener(new SOEditTextOnEditorActionListener() {
                public boolean onEditorAction(SOEditText var1, int var2, KeyEvent var3) {
                    if (var2 == EditorInfo.IME_ACTION_SEARCH
                            || var2 == EditorInfo.IME_ACTION_GO
                            || var2 == EditorInfo.IME_ACTION_DONE
                            || var2 == EditorInfo.IME_ACTION_NEXT
                            || (var3 != null && var3.getKeyCode() == KeyEvent.KEYCODE_ENTER && var3.getAction() == KeyEvent.ACTION_DOWN)) {
                        NUIDocView.this.onSearchNext();
                        return true;
                    } else {
                        return false;
                    }
                }
            });
            this.edtSearchTextInput.setOnKeyListener(new OnKeyListener() {
                public boolean onKey(View var1, int var2, KeyEvent var3) {
                    return var2 == 67 && NUIDocView.this.edtSearchTextInput.getSelectionStart() == 0
                            && NUIDocView.this.edtSearchTextInput.getSelectionEnd() == 0;
                }
            });
        }
        if (this.btnSearchNext != null) {
            this.btnSearchNext.setEnabled(false);
        }
        if (this.btnSearchPrevious != null) {
            this.btnSearchPrevious.setEnabled(false);
        }
        if (this.edtSearchTextInput != null) {
            this.edtSearchTextInput.addTextChangedListener(new TextWatcher() {
                public void afterTextChanged(Editable var1) {
                }

                public void beforeTextChanged(CharSequence var1, int var2, int var3, int var4) {
                }

                public void onTextChanged(CharSequence charSequence, int var2, int var3, int var4) {
                    if (btnClearSearchText != null) {
                        if (charSequence != null && charSequence.length() > 0) {
                            btnClearSearchText.setVisibility(View.VISIBLE);
                        } else {
                            btnClearSearchText.setVisibility(View.GONE);
                        }
                    }
                    if (charSequence == null || charSequence.toString().trim().isEmpty()) {
                        NUIDocView.this.clearSearchResultHighlight();
                    } else {
                        NUIDocView.this.mCurrentSearchPage = -1;
                        NUIDocView.this.mCurrentSearchRect = null;
                        NUIDocView.this.mSearchDirection = 0;
                    }
                    NUIDocView.this.setSearchStart();
                    var2 = charSequence != null ? charSequence.toString().length() : 0;
                    boolean var6 = false;
                    boolean var7;
                    var7 = var2 > 0;

                    if (NUIDocView.this.btnSearchNext != null) {
                        NUIDocView.this.btnSearchNext.setEnabled(var7);
                    }
                    var7 = var6;
                    if (charSequence != null && !charSequence.toString().isEmpty()) {
                        var7 = true;
                    }

                    if (NUIDocView.this.btnSearchPrevious != null) {
                        NUIDocView.this.btnSearchPrevious.setEnabled(var7);
                    }
                }
            });
            this.edtSearchTextInput.setCustomSelectionActionModeCallback(Utilities.editFieldDlpHandler);
        }

        this.btnPrint = (ImageView) this.createToolbarButton(R.id.btnPrint);

        this.btnSave = (ImageView) this.createToolbarButton(R.id.btnSave);
        this.btnSaveAsPdf = (ImageView) this.createToolbarButton(R.id.btnSaveAsPdf);

        this.onDeviceSizeChange();
        this.setConfigurableButtons();

        this.mAdapter = this.createAdapter();
        DocView var5 = this.createMainView(this.activity());
        this.mDocView = var5;
        var5.setHost(this);
        this.mDocView.setAdapter(this.mAdapter);
        this.mDocView.setConfigOptions(this.mConfigOptions);
        if (this.usePagesView()) {
            DocListPagesView var6 = new DocListPagesView(this.activity());
            this.mDocListPageViews = var6;
            var6.setHost(this);
            this.mDocListPageViews.setAdapter(this.mAdapter);
            this.mDocListPageViews.setMainView(this.mDocView);
            this.mDocListPageViews.setBorderColor(this.mDocView.getBorderColor());
        }

        RelativeLayout var7 = this.findViewById(R.id.doc_inner_container);
        if (var7 != null && this.mDocView != null) {
            var7.addView(this.mDocView, 0);
            this.mDocView.setup(var7);
            this.setupFastScroller(var7);
        }

        this.setupMagnifierOverlay();
        this.setupSelectionToolbar();
        if (this.usePagesView()) {
            RelativeLayout pagesContainer = this.findViewById(R.id.pages_container);
            if (pagesContainer != null && this.mDocListPageViews != null) {
                pagesContainer.addView(this.mDocListPageViews);
                this.mDocListPageViews.setup(pagesContainer);
                this.mDocListPageViews.setCanManipulatePages(this.canCanManipulatePages());
            }
        }

        this.tvTittle = this.findViewById(R.id.tvTittle);
        this.tvTittleEdit = this.findViewById(R.id.tv_title_edit);
        this.btnSaveEdit = (ImageView) this.createToolbarButton(R.id.iv_save_edit);

        if (this.mConfigOptions.r()) {
            this.mSoFileDatabase = SOFileDatabase.getDatabase();
        }

        final Activity var9 = this.activity();
        this.getViewTreeObserver().addOnGlobalLayoutListener(new OnGlobalLayoutListener() {
            public void onGlobalLayout() {
                if (NUIDocView.this.mFinished) {
                    NUIDocView.this.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                } else {
                    NUIDocView.this.f();
                }
            }
        });
        if (this.mDocView != null) {
            this.mDocView.getViewTreeObserver().addOnGlobalLayoutListener(new OnGlobalLayoutListener() {
                public void onGlobalLayout() {
                    if (NUIDocView.this.mDocView != null) {
                        NUIDocView.this.mDocView.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                        NUIDocView var1;
                        if (NUIDocView.this.mIsSession) {
                            var1 = NUIDocView.this;
                            var1.l = var1.mSession.getUserPath();
                            var1 = NUIDocView.this;
                            var1.setupForDocType(var1.l);
                            if (!NUIDocView.this.mConfigOptions.r()) {
                                throw new UnsupportedOperationException();
                            }
                            NUIDocView.this.showProgressDialog();
                            var1 = NUIDocView.this;
                            var1.mSOFileState = var1.mSoFileDatabase.stateForPath(NUIDocView.this.l, NUIDocView.this.T);
                            NUIDocView.this.mSOFileState.setForeignData(NUIDocView.this.U);
                            NUIDocView.this.mSession.setFileState(NUIDocView.this.mSOFileState);
                            NUIDocView.this.mSOFileState.openFile(NUIDocView.this.T);
                            NUIDocView.this.mSOFileState.setHasChanges(false);
                            var1 = NUIDocView.this;
                            var1.setFooterText(var1.mSOFileState.getUserPath());
                            NUIDocView.this.mDocView.setDoc(NUIDocView.this.mSession.getDoc());
                            if (NUIDocView.this.usePagesView()) {
                                NUIDocView.this.mDocListPageViews.setDoc(NUIDocView.this.mSession.getDoc());
                            }

                            NUIDocView.this.mAdapter.setDoc(NUIDocView.this.mSession.getDoc());
                            NUIDocView.this.mSession.setSODocSessionLoadListener(new SODocSessionLoadListener() {
                                public void onCancel() {
                                    NUIDocView.this.dismissProgressDialog();
                                }

                                public void onDocComplete() {
                                    NUIDocView.this.dismissProgressDialog();
                                    NUIDocView.this.onDocCompleted();
                                    NUIDocView.this.setPageNumberText();
                                }

                                public void onError(int var1, int var2) {
                                    if (NUIDocView.this.mSession.isOpen()) {
                                        NUIDocView.this.setDisableClick();
                                        NUIDocView.this.dismissProgressDialog();
                                        if (!NUIDocView.this.mSession.isCancelled() || var1 != 6) {
                                            if (var1 == 6) {
                                                NUIDocView.this.handlePasswordError();
                                            } else {
                                                String var3 = Utilities
                                                        .getOpenErrorDescription(NUIDocView.this.getContext(), var1);
                                                Utilities.showMessage(var9,
                                                        NUIDocView.this.getContext().getString(R.string.editor_error),
                                                        var3);
                                            }
                                        }
                                    }

                                }

                                public void onLayoutCompleted() {
                                    NUIDocView.this.onLayoutChanged();
                                }

                                public void onPageLoad(int var1) {
                                    NUIDocView.this.dismissProgressDialog();
                                    NUIDocView.this.onPageLoaded(var1);
                                }

                                public void onSelectionChanged(int var1, int var2) {
                                    NUIDocView.this.onSelectionMonitor();
                                }
                            });
                            if (NUIDocView.this.usePagesView()) {
                                float var2 = (float) NUIDocView.this.getResources()
                                        .getInteger(R.integer.editor_pagelist_width_percentage) / 100.0F;
                                NUIDocView.this.mDocListPageViews.setScale(var2);
                            }
                        } else {
                            label74: {
                                if (NUIDocView.this.mState != null) {
                                    if (!NUIDocView.this.mConfigOptions.r()) {
                                        throw new UnsupportedOperationException();
                                    }

                                    var1 = NUIDocView.this;
                                    var1.l = var1.mState.getOpenedPath();
                                    // var1 = NUIDocView.this;
                                    var1.setupForDocType(var1.l);
                                    // var1 = NUIDocView.this;
                                    var1.setFooterText(var1.mState.getUserPath());
                                    NUIDocView.this.showProgressDialog();
                                    // var1 = NUIDocView.this;
                                    var1.mSOFileState = var1.mState;
                                    NUIDocView.this.mSOFileState.openFile(NUIDocView.this.T);
                                    // var1 = NUIDocView.this;
                                    var1.mSession = new SODocSession(var9, var1.ah);
                                    NUIDocView.this.mSession.setFileState(NUIDocView.this.mSOFileState);
                                    NUIDocView.this.mSession
                                            .setSODocSessionLoadListener(new SODocSessionLoadListener() {
                                                public void onCancel() {
                                                    NUIDocView.this.dismissProgressDialog();
                                                }

                                                public void onDocComplete() {
                                                    if (!NUIDocView.this.mFinished) {
                                                        NUIDocView.this.dismissProgressDialog();
                                                        NUIDocView.this.onDocCompleted();
                                                    }
                                                }

                                                public void onError(int var1, int var2) {
                                                    if (!NUIDocView.this.mFinished) {
                                                        NUIDocView.this.setDisableClick();
                                                        NUIDocView.this.dismissProgressDialog();
                                                        if (!NUIDocView.this.mSession.isCancelled() || var1 != 6) {
                                                            if (var1 == 6) {
                                                                NUIDocView.this.handlePasswordError();
                                                            } else {
                                                                String var3 = Utilities.getOpenErrorDescription(
                                                                        NUIDocView.this.getContext(), var1);
                                                                Utilities.showMessage(var9, NUIDocView.this.getContext()
                                                                        .getString(R.string.editor_error), var3);
                                                            }
                                                        }

                                                    }
                                                }

                                                public void onLayoutCompleted() {
                                                    NUIDocView.this.onLayoutChanged();
                                                }

                                                public void onPageLoad(int var1) {
                                                    if (!NUIDocView.this.mFinished) {
                                                        NUIDocView.this.dismissProgressDialog();
                                                        NUIDocView.this.onPageLoaded(var1);
                                                    }
                                                }

                                                public void onSelectionChanged(int var1, int var2) {
                                                    NUIDocView.this.onSelectionMonitor();
                                                }
                                            });

                                } else {
                                    Uri var6 = NUIDocView.this.mStartUri;
                                    String var3 = var6.getScheme();
                                    if (var3 != null && var3.equalsIgnoreCase("content")) {
                                        String var7 = com.artifex.solib.a.b(NUIDocView.this.getContext(), var6);
                                        if (var7.equals("---fileOpen")) {
                                            Utilities.showMessage(var9,
                                                    NUIDocView.this.getContext()
                                                            .getString(R.string.editor_content_error),
                                                    NUIDocView.this.getContext()
                                                            .getString(R.string.editor_error_opening_from_other_app));
                                            return;
                                        }

                                        if (var7.startsWith("---")) {
                                            String var4 = NUIDocView.this.getResources()
                                                    .getString(R.string.editor_cant_create_temp_file);
                                            var3 = NUIDocView.this.getContext()
                                                    .getString(R.string.editor_content_error);
                                            String var11 = NUIDocView.this.getContext()
                                                    .getString(R.string.editor_error_opening_from_other_app) +
                                                    ": \n\n" +
                                                    var4;
                                            Utilities.showMessage(var9, var3, var11);
                                            return;
                                        }

                                        NUIDocView.this.l = var7;
                                        if (NUIDocView.this.T) {
                                            NUIDocView.this.addDeleteOnClose(var7);
                                        }
                                    } else {
                                        NUIDocView.this.l = var6.getPath();
                                        if (NUIDocView.this.l == null) {
                                            Utilities.showMessage(var9,
                                                    NUIDocView.this.getContext()
                                                            .getString(R.string.editor_invalid_file_name),
                                                    NUIDocView.this.getContext()
                                                            .getString(R.string.editor_error_opening_from_other_app));
                                            String var8 = " Uri has no path: " +
                                                    var6;
                                            Log.e("NUIDocView", var8);
                                            return;
                                        }
                                    }

                                    var1 = NUIDocView.this;
                                    var1.setupForDocType(var1.l);
                                    // var1 = NUIDocView.this;
                                    var1.setFooterText(var1.l);
                                    NUIDocView.this.showProgressDialog();
                                    NUIDocView var9x;
                                    SOFileState var10;
                                    if (NUIDocView.this.mConfigOptions.r()) {
                                        var9x = NUIDocView.this;
                                        var10 = var9x.mSoFileDatabase.stateForPath(NUIDocView.this.l,
                                                NUIDocView.this.T);
                                    } else {
                                        var9x = NUIDocView.this;
                                        var10 = new SOFileStateDummy(var9x.l);
                                    }

                                    var9x.mSOFileState = var10;
                                    NUIDocView.this.mSOFileState.openFile(NUIDocView.this.T);
                                    NUIDocView.this.mSOFileState.setHasChanges(false);
                                    // var1 = NUIDocView.this;
                                    var1.mSession = new SODocSession(var9, var1.ah);
                                    NUIDocView.this.mSession.setFileState(NUIDocView.this.mSOFileState);
                                    NUIDocView.this.mSession
                                            .setSODocSessionLoadListener(new SODocSessionLoadListener() {
                                                public void onCancel() {
                                                    NUIDocView.this.setDisableClick();
                                                    NUIDocView.this.dismissProgressDialog();
                                                }

                                                public void onDocComplete() {
                                                    if (!NUIDocView.this.mFinished) {
                                                        NUIDocView.this.dismissProgressDialog();
                                                        NUIDocView.this.onDocCompleted();
                                                    }
                                                }

                                                public void onError(int var1, int var2) {
                                                    if (!NUIDocView.this.mFinished) {
                                                        NUIDocView.this.setDisableClick();
                                                        NUIDocView.this.dismissProgressDialog();
                                                        if (!NUIDocView.this.mSession.isCancelled() || var1 != 6) {
                                                            if (var1 == 6) {
                                                                NUIDocView.this.handlePasswordError();
                                                            } else {
                                                                String var3 = Utilities.getOpenErrorDescription(
                                                                        NUIDocView.this.getContext(), var1);
                                                                Utilities.showMessage(var9, NUIDocView.this.getContext()
                                                                        .getString(R.string.editor_error), var3);
                                                            }
                                                        }

                                                    }
                                                }

                                                public void onLayoutCompleted() {
                                                    NUIDocView.this.onLayoutChanged();
                                                }

                                                public void onPageLoad(int var1) {
                                                    if (!NUIDocView.this.mFinished) {
                                                        NUIDocView.this.dismissProgressDialog();
                                                        NUIDocView.this.onPageLoaded(var1);
                                                    }
                                                }

                                                public void onSelectionChanged(int var1, int var2) {
                                                    NUIDocView.this.onSelectionMonitor();
                                                }
                                            });

                                }
                                String openPath = NUIDocView.this.mSOFileState != null ? NUIDocView.this.mSOFileState.getInternalPath() : NUIDocView.this.l;
                                if (openPath != null) {
                                    File internalFile = new File(openPath);
                                    Log.d("NUIDocView", "Attempting openPath: " + openPath + " exists=" + internalFile.exists() + " len=" + internalFile.length() + " original l=" + NUIDocView.this.l);
                                    if (!internalFile.exists() || internalFile.length() == 0) {
                                        if (NUIDocView.this.l != null) {
                                            File origFile = new File(NUIDocView.this.l);
                                            if (origFile.exists() && origFile.length() > 0) {
                                                try {
                                                    File parent = internalFile.getParentFile();
                                                    if (parent != null && !parent.exists()) parent.mkdirs();
                                                    try (java.io.FileInputStream in = new java.io.FileInputStream(origFile);
                                                         java.io.FileOutputStream out = new java.io.FileOutputStream(internalFile)) {
                                                        byte[] buf = new byte[32768];
                                                        int len;
                                                        while ((len = in.read(buf)) > 0) out.write(buf, 0, len);
                                                        out.flush();
                                                    }
                                                } catch (Exception ex) {
                                                    Log.e("NUIDocView", "Fallback copy from l to internalPath failed", ex);
                                                }
                                                if (!internalFile.exists() || internalFile.length() == 0) {
                                                    openPath = NUIDocView.this.l;
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    openPath = NUIDocView.this.l;
                                }
                                NUIDocView.this.mSession.open(openPath);
                                NUIDocView.this.mDocView.setDoc(NUIDocView.this.mSession.getDoc());
                                if (NUIDocView.this.usePagesView()) {
                                    NUIDocView.this.mDocListPageViews.setDoc(NUIDocView.this.mSession.getDoc());
                                }
                                NUIDocView.this.mAdapter.setDoc(NUIDocView.this.mSession.getDoc());
                                if (!NUIDocView.this.usePagesView()) {
                                    break label74;
                                }

                                NUIDocView.this.mDocListPageViews.setScale(0.2F);
                            }
                        }

                        NUIDocView.this.createInputView();
                    }

                }
            });

        } else {
            Log.e(NUIDocView.class.getName(), "mDocView is null, unable to add GlobalLayoutListener");
        }

        if (Utilities.isPhoneDevice(this.activity())) {
            this.scaleHeader();
        }

    }

    protected void createRecyclerColor() {
        this.llTextColorContainer = this.findViewById(R.id.text_color_recyclerView);
        this.llBgColorContainer = this.findViewById(R.id.bg_color_recyclerView);

        RecyclerView recyclerBgColor = this.findViewById(R.id.recyclerBgColor);
        LinearLayoutManager layoutManager1 = new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL,
                false);
        recyclerBgColor.setLayoutManager(layoutManager1);
        recyclerBgColor.setHasFixedSize(true);

        ColorSelectionAdapter adapterBgColor = new ColorSelectionAdapter(Constants.getColorBgList(), 0,
                new ColorSelectionAdapter.ColorChangedListener_ColorSelection() {
                    @Override
                    public void onColorChanged(String var1) {
                        if (var1.equals("transparent")) {
                            NUIDocView.this.mSession.getDoc().setSelectionBackgroundTransparent();
                        } else {
                            NUIDocView.this.mSession.getDoc().setSelectionBackgroundColor(var1);
                        }
                        Utils.showHideView(getContext(), llBgColorContainer, false, R.dimen.cm_dp_44);
                        btnTextBg.setChoose(false);

                    }
                });
        recyclerBgColor.setAdapter(adapterBgColor);

        RecyclerView recyclerTextColor = this.findViewById(R.id.recyclerColor);
        LinearLayoutManager layoutManager2 = new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL,
                false);
        recyclerTextColor.setLayoutManager(layoutManager2);
        recyclerTextColor.setHasFixedSize(true);
        ColorSelectionAdapter adapterTextColor = new ColorSelectionAdapter(Constants.getColorTextList(), 0,
                new ColorSelectionAdapter.ColorChangedListener_ColorSelection() {
                    @Override
                    public void onColorChanged(String var1) {
                        NUIDocView.this.mSession.getDoc().setSelectionFontColor(var1);
                        Utils.showHideView(getContext(), llTextColorContainer, false, R.dimen.cm_dp_44);
                        btnTextColor.setChoose(false);

                    }
                });
        recyclerTextColor.setAdapter(adapterTextColor);
    }

    public boolean canCanManipulatePages() {
        return false;
    }

    @Override
    public void clickSheetButton(int var1, boolean var2) {
    }

    protected PageAdapter createAdapter() {
        return new PageAdapter(this.getContext(), this, 1);
    }

    protected void createEditButtons() {
        this.btnFontUp = (EditBtn) this.createToolbarButton(R.id.btn_text_size_up);
        this.btnFontDown = (EditBtn) this.createToolbarButton(R.id.btn_text_size_down);
        this.btnTextColor = (EditBtn) this.createToolbarButton(R.id.btn_text_color);
        this.btnTextBg = (EditBtn) this.createToolbarButton(R.id.btn_text_bg);

        this.btnCut = (EditBtn) this.createToolbarButton(R.id.btn_cut);
        this.btnCopy = (EditBtn) this.createToolbarButton(R.id.btn_copy);
        this.btnPaste = (EditBtn) this.createToolbarButton(R.id.btn_paste);

        this.btnTextBold = (EditBtn) this.createToolbarButton(R.id.btn_text_bold);

        this.btnTextItalic = (EditBtn) this.createToolbarButton(R.id.btn_text_italic);
        this.btnTextUnder = (EditBtn) this.createToolbarButton(R.id.btn_text_under);
        this.btnTextStrikeTrough = (EditBtn) this.createToolbarButton(R.id.btn_striketrough);
    }

    protected void createEditButtons2() {
        this.btnListBullets = (EditBtn) this.createToolbarButton(R.id.btn_list_bullets);
        this.btnListNumbers = (EditBtn) this.createToolbarButton(R.id.btn_list_numbers);
        this.btnAlignLeft = (EditBtn) this.createToolbarButton(R.id.btn_align_left);
        this.btnAlignCenter = (EditBtn) this.createToolbarButton(R.id.btn_align_center);
        this.btnAlignRight = (EditBtn) this.createToolbarButton(R.id.btn_align_right);
        this.btnAlignJustify = (EditBtn) this.createToolbarButton(R.id.btn_align_justify);
        this.btnIndentIncrease = (EditBtn) this.createToolbarButton(R.id.btn_indent_increase);
        this.btnIndentDecrease = (EditBtn) this.createToolbarButton(R.id.btn_indent_decrease);
    }

    protected void createInputView() {
        RelativeLayout var1 = this.findViewById(R.id.doc_inner_container);
        InputView var2 = new InputView(this.getContext(), this.mSession.getDoc(), this);
        this.inputView = var2;
        var1.addView(var2);
    }

    protected boolean isRedactionMode() {
        return false;
    }

    protected void createInsertButtons() {
        this.btnInsertImage = (EditBtn) this.createToolbarButton(R.id.btn_insert_image);
        this.btnInsertPhoto = (EditBtn) this.createToolbarButton(R.id.btn_insert_photo);

    }

    protected DocView createMainView(Activity var1) {
        return new DocView(var1);
    }

    /*
     * Setup CircularMagnifierView overlay across PDF, DOC, and PPT
     */
    protected void setupMagnifierOverlay() {
        try {
            if (mCircularMagnifierView == null) {
                mCircularMagnifierView = new CircularMagnifierView(getContext());
                this.addView(mCircularMagnifierView, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                ));
                mCircularMagnifierView.setVisibility(GONE);

                DocView mainView = getDocView();
                if (mainView instanceof MagnifierDocViewInterface) {
                    MagnifierDocViewInterface magDocView = (MagnifierDocViewInterface) mainView;
                    magDocView.setMagnifierView(mCircularMagnifierView);

                    magDocView.setSelectionCallback(new MagnifierDocViewInterface.SelectionCallback() {
                        @Override
                        public void onSelectionStarted() {
                            hideSelectionToolbar();
                        }

                        @Override
                        public void onSelectionFinished(boolean hasSelection, float lastTouchX, float lastTouchY, String selectedText) {
                            mCurrentSelectedText = selectedText != null ? selectedText.trim() : "";
                            Log.d("PDFSelection", "NUIDocView onSelectionFinished: hasSelection=" + hasSelection + ", text=\"" + mCurrentSelectedText + "\" (len=" + mCurrentSelectedText.length() + ")");
                            if (isEditingSelection()) {
                                return;
                            }
                            if (hasSelection && !mCurrentSelectedText.isEmpty()) {
                                showSelectionToolbar(lastTouchX, lastTouchY);
                            } else {
                                hideSelectionToolbar();
                            }
                        }

                        @Override
                        public void onSelectionDismissRequested() {
                            if (isEditingSelection()) {
                                return;
                            }
                            mCurrentSelectedText = "";
                            hideSelectionToolbar();
                        }

                        @Override
                        public void onSingleTap() {
                            toggleDocumentToolbars();
                        }
                    });
                }
            }
        } catch (Throwable t) {
            Log.e("NUIDocView", "Failed to setup magnifier overlay", t);
        }
    }

    /*
     * Setup Floating Selection Action Toolbar (Copy, Edit, Share) across PDF, DOC, and PPT
     */
    protected void setupSelectionToolbar() {
        try {
            if (mSelectionActionToolbar == null) {
                LayoutInflater inflater = LayoutInflater.from(getContext());
                mSelectionActionToolbar = inflater.inflate(R.layout.view_text_selection_actions, this, false);

                FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );
                mSelectionActionToolbar.setLayoutParams(lp);
                mSelectionActionToolbar.setVisibility(GONE);
                this.addView(mSelectionActionToolbar);

                // Copy Action: copies verified text, shows Toast, clears selection highlight per lifecycle rule
                View actionCopy = mSelectionActionToolbar.findViewById(R.id.actionCopy);
                if (actionCopy != null) {
                    actionCopy.setOnClickListener(new OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            String text = getVerifiedSelectedText();
                            Log.d("PDFSelection", "Copy action clicked: \"" + text + "\"");
                            if (!text.isEmpty()) {
                                try {
                                    ClipboardManager cm = (ClipboardManager) getContext().getSystemService(Context.CLIPBOARD_SERVICE);
                                    if (cm != null) {
                                        ClipData clip = ClipData.newPlainText("Copied Text", text);
                                        cm.setPrimaryClip(clip);
                                        Toast.makeText(getContext(), getContext().getString(R.string.message_copied_to_clipboard), Toast.LENGTH_SHORT).show();
                                    }
                                } catch (Exception e) {
                                    e.printStackTrace();
                                    Toast.makeText(getContext(), "Failed to copy to clipboard", Toast.LENGTH_SHORT).show();
                                }
                            } else {
                                Toast.makeText(getContext(), "No selectable text found on this page", Toast.LENGTH_SHORT).show();
                            }
                            // Dismiss toolbar & clear selection so no lingering highlight remains after Copy
                            hideSelectionToolbar();
                            clearActiveSelection();
                        }
                    });
                }

                // Share Action: shares verified selected text
                View actionShare = mSelectionActionToolbar.findViewById(R.id.actionShare);
                if (actionShare != null) {
                    actionShare.setOnClickListener(new OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            String textToShare = getVerifiedSelectedText();
                            Log.d("PDFSelection", "Share action clicked: \"" + textToShare + "\"");
                            if (!textToShare.isEmpty()) {
                                try {
                                    ClipboardManager cm = (ClipboardManager) getContext().getSystemService(Context.CLIPBOARD_SERVICE);
                                    if (cm != null) {
                                        ClipData clip = ClipData.newPlainText("Copied Text", textToShare);
                                        cm.setPrimaryClip(clip);
                                    }
                                } catch (Exception ignored) {}
                                try {
                                    Intent shareIntent = new Intent(Intent.ACTION_SEND);
                                    shareIntent.setType("text/plain");
                                    shareIntent.putExtra(Intent.EXTRA_TEXT, textToShare);
                                    getContext().startActivity(Intent.createChooser(shareIntent, "Share text"));
                                } catch (Exception e) {
                                    e.printStackTrace();
                                    Toast.makeText(getContext(), "Failed to open share dialog", Toast.LENGTH_SHORT).show();
                                }
                            } else {
                                Toast.makeText(getContext(), "No selectable text found on this page", Toast.LENGTH_SHORT).show();
                            }
                            hideSelectionToolbar();
                        }
                    });
                }

                // Edit Action: dismisses floating toolbar, enters edit mode, and keeps selected text highlighted on screen
                View actionEdit = mSelectionActionToolbar.findViewById(R.id.actionEdit);
                if (actionEdit != null) {
                    actionEdit.setOnClickListener(new OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            startEditingSelection();
                        }
                    });
                }
            }
        } catch (Throwable t) {
            Log.e("NUIDocView", "Failed to setup selection toolbar", t);
        }
    }

    public boolean isEditingSelection() {
        return this.isEditingSelection;
    }

    public void setEditingSelection(boolean editing) {
        this.isEditingSelection = editing;
        DocView dv = getDocView();
        if (dv instanceof MagnifierDocViewInterface) {
            ((MagnifierDocViewInterface) dv).setEditingSelection(editing);
        }
    }

    public void startEditingSelection() {
        setEditingSelection(true);
        hideSelectionToolbar();
        if (this.btnEditTab != null) {
            this.btnEditTab.performClick();
        } else {
            activity().runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    NUIDocView.this.h();
                    onSelectionChanged();
                    if (bottomToolBar != null) {
                        bottomToolBar.setClickable(false);
                        bottomToolBar.setFocusable(false);
                    }
                    NUIDocView.this.setEnableBottomBtn(false);
                    if (headerContainer != null) headerContainer.setVisibility(VISIBLE);
                    if (bottomContainer != null) bottomContainer.setVisibility(VISIBLE);
                    isFullScreen = true;
                    if (bottomToolBarEdit != null) bottomToolBarEdit.setVisibility(VISIBLE);
                    if (toolbarSearchContainer != null) toolbarSearchContainer.setVisibility(GONE);
                    if (toolbarContainer != null) toolbarContainer.setVisibility(GONE);
                    if (toolbarEditContainer != null) toolbarEditContainer.setVisibility(VISIBLE);
                    layoutNow();
                }
            });
        }
    }

    public void clearActiveSelection() {
        clearActiveSelection(false);
    }

    public void clearActiveSelection(boolean force) {
        if (!force && isEditingSelection()) {
            return;
        }
        mCurrentSelectedText = "";
        DocView dv = getDocView();
        if (dv instanceof MagnifierDocViewInterface) {
            ((MagnifierDocViewInterface) dv).clearActiveSelection(force);
        } else if (dv != null) {
            try {
                if (getDoc() != null) {
                    getDoc().clearSelection();
                }
                dv.onSelectionChanged();
            } catch (Exception ignored) {}
        }
    }

    protected String getVerifiedSelectedText() {
        if (mCurrentSelectedText != null && !mCurrentSelectedText.trim().isEmpty()) {
            return mCurrentSelectedText.trim();
        }
        DocView dv = getDocView();
        if (dv instanceof MagnifierDocViewInterface) {
            String text = ((MagnifierDocViewInterface) dv).getSelectedText();
            if (text != null && !text.trim().isEmpty()) {
                mCurrentSelectedText = text.trim();
                return mCurrentSelectedText;
            }
        }
        try {
            if (getDoc() != null) {
                String text = getDoc().getSelectionAsText();
                if (text != null && !text.trim().isEmpty()) {
                    mCurrentSelectedText = text.trim();
                    return mCurrentSelectedText;
                }
                getDoc().selectionCopyToClip();
                text = getDoc().getClipboardAsText();
                if (text != null && !text.trim().isEmpty()) {
                    mCurrentSelectedText = text.trim();
                    return mCurrentSelectedText;
                }
            }
        } catch (Exception ignored) {}
        return "";
    }

    protected void showSelectionToolbar(float fallbackX, float fallbackY) {
        if (isEditingSelection()) {
            return;
        }
        if (mSelectionActionToolbar == null) {
            setupSelectionToolbar();
        }
        if (mSelectionActionToolbar == null) {
            return;
        }

        View actionEdit = mSelectionActionToolbar.findViewById(R.id.actionEdit);
        if (actionEdit != null) {
            if (this instanceof NUIDocViewOther) {
                actionEdit.setVisibility(GONE);
            } else {
                actionEdit.setVisibility(VISIBLE);
            }
        }

        mSelectionActionToolbar.measure(
                MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED),
                MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        );
        int toolbarW = mSelectionActionToolbar.getMeasuredWidth();
        int toolbarH = mSelectionActionToolbar.getMeasuredHeight();

        float anchorX = fallbackX;
        float anchorY = fallbackY;
        float boxHeight = 0f;
        boolean anchoredToBox = false;

        try {
            DocView dv = getDocView();
            if (dv instanceof MagnifierDocViewInterface) {
                DocPageView pageView = ((MagnifierDocViewInterface) dv).getSelectedPageView();
                if (pageView != null) {
                    SOSelectionLimits limits = pageView.selectionLimits();
                    if (limits != null && limits.getBox() != null) {
                        Rect viewRect = pageView.pageToView(limits.getBox());
                        int[] pvLoc = new int[2];
                        pageView.getLocationInWindow(pvLoc);
                        int[] rootLoc = new int[2];
                        getLocationInWindow(rootLoc);
                        anchorX = (pvLoc[0] - rootLoc[0]) + viewRect.centerX();
                        anchorY = (pvLoc[1] - rootLoc[1]) + viewRect.top;
                        boxHeight = viewRect.height();
                        anchoredToBox = true;
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        if (!anchoredToBox) {
            DocView docView = getDocView();
            if (docView != null) {
                int[] docLoc = new int[2];
                docView.getLocationInWindow(docLoc);
                int[] rootLoc = new int[2];
                getLocationInWindow(rootLoc);
                anchorX += (docLoc[0] - rootLoc[0]);
                anchorY += (docLoc[1] - rootLoc[1]);
            }
        }

        float posX = anchorX - (toolbarW / 2f);
        posX = Math.max(16f, Math.min(posX, getWidth() - toolbarW - 16f));

        float margin = Utilities.convertDpToPixel(14f);
        float posY = anchorY - toolbarH - margin;
        if (posY < margin) {
            posY = anchorY + (boxHeight > 0 ? boxHeight : 0) + margin;
        }
        posY = Math.max(margin, Math.min(posY, getHeight() - toolbarH - margin));

        mSelectionActionToolbar.setX(posX);
        mSelectionActionToolbar.setY(posY);
        mSelectionActionToolbar.setAlpha(0f);
        mSelectionActionToolbar.setVisibility(VISIBLE);
        mSelectionActionToolbar.animate().alpha(1f).setDuration(180).start();
    }

    protected void hideSelectionToolbar() {
        if (mSelectionActionToolbar != null && mSelectionActionToolbar.getVisibility() == VISIBLE) {
            mSelectionActionToolbar.animate().alpha(0f).setDuration(120).withEndAction(new Runnable() {
                @Override
                public void run() {
                    if (mSelectionActionToolbar != null) {
                        mSelectionActionToolbar.setVisibility(GONE);
                    }
                }
            }).start();
        }
    }

    public boolean isEditingActive() {
        return (this.toolbarEditContainer != null && this.toolbarEditContainer.getVisibility() == VISIBLE)
                || (this.bottomToolBarEdit != null && this.bottomToolBarEdit.getVisibility() == VISIBLE);
    }

    public void toggleDocumentToolbars() {
        if (isEditingActive()) {
            if (this.toolbarEditContainer != null) this.toolbarEditContainer.setVisibility(VISIBLE);
            if (this.bottomToolBarEdit != null) this.bottomToolBarEdit.setVisibility(VISIBLE);
            if (this.headerContainer != null) this.headerContainer.setVisibility(VISIBLE);
            if (this.bottomContainer != null) this.bottomContainer.setVisibility(VISIBLE);
            return;
        }
        if (this.toolbarSearchContainer != null && this.toolbarSearchContainer.getVisibility() == VISIBLE) {
            return;
        }
        boolean isCurrentlyVisible = (this.headerContainer != null && this.headerContainer.getVisibility() == VISIBLE)
                || (this.bottomContainer != null && this.bottomContainer.getVisibility() == VISIBLE);
        if (isCurrentlyVisible) {
            this.onFullScreenHide();
            this.isFullScreen = false;
        } else {
            this.onFullScreenShow();
            this.isFullScreen = true;
        }
    }

    protected View createToolbarButton(int idView) {
        View mView = this.findViewById(idView);
        if (mView != null) {
            mView.setOnClickListener(this);
        }

        return mView;
    }

    protected void defocusInputView() {
        InputView var1 = this.inputView;
        if (var1 != null) {
            var1.clearFocus();
        }

    }

    public void doArrowKey(KeyEvent var1) {
        boolean var2 = var1.isShiftPressed();
        boolean var3 = var1.isAltPressed();
        switch (var1.getKeyCode()) {
            case 19:
                if (!var2 && !var3) {
                    this.mSession.getDoc().processKeyCommand(2);
                }

                if (var2 && !var3) {
                    this.mSession.getDoc().processKeyCommand(12);
                }

                if (!var2 && var3) {
                    this.mSession.getDoc().processKeyCommand(6);
                }

                if (var2 && var3) {
                    this.mSession.getDoc().processKeyCommand(14);
                }

                this.onTyping();
                return;
            case 20:
                if (!var2 && !var3) {
                    this.mSession.getDoc().processKeyCommand(3);
                }

                if (var2 && !var3) {
                    this.mSession.getDoc().processKeyCommand(13);
                }

                if (!var2 && var3) {
                    this.mSession.getDoc().processKeyCommand(7);
                }

                if (var2 && var3) {
                    this.mSession.getDoc().processKeyCommand(15);
                }

                this.onTyping();
                return;
            case 21:
                if (!var2 && !var3) {
                    this.mSession.getDoc().processKeyCommand(0);
                }

                if (var2 && !var3) {
                    this.mSession.getDoc().processKeyCommand(8);
                }

                if (!var2 && var3) {
                    this.mSession.getDoc().processKeyCommand(4);
                }

                if (var2 && var3) {
                    this.mSession.getDoc().processKeyCommand(10);
                }

                this.onTyping();
                return;
            case 22:
                if (!var2 && !var3) {
                    this.mSession.getDoc().processKeyCommand(1);
                }

                if (var2 && !var3) {
                    this.mSession.getDoc().processKeyCommand(9);
                }

                if (!var2 && var3) {
                    this.mSession.getDoc().processKeyCommand(5);
                }

                if (var2 && var3) {
                    this.mSession.getDoc().processKeyCommand(11);
                }

                this.onTyping();
                return;
            default:
        }
    }

    public void doBold() {
        SODoc var1 = this.mSession.getDoc();
        boolean var2 = !var1.getSelectionIsBold();
        this.btnTextBold.setSelected(var2);
        var1.setSelectionIsBold(var2);
    }

    public void doCopy() {
        if (this.mSession != null && this.mSession.getDoc() != null) {
            SODoc doc = this.mSession.getDoc();
            doc.I();
            try {
                String text = getVerifiedSelectedText();
                if (!text.isEmpty()) {
                    ClipboardManager cm = (ClipboardManager) getContext().getSystemService(Context.CLIPBOARD_SERVICE);
                    if (cm != null) {
                        ClipData clip = ClipData.newPlainText("Copied Text", text);
                        cm.setPrimaryClip(clip);
                        Toast.makeText(getContext(), getContext().getString(R.string.message_copied_to_clipboard), Toast.LENGTH_SHORT).show();
                    }
                }
                clearActiveSelection();
                hideSelectionToolbar();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    public void doCut() {
        this.mSession.getDoc().H();
    }

    public void doInsertImage(String var1) {
        if (!com.artifex.solib.a.b(var1)) {
            Utilities.showMessage((Activity) this.getContext(),
                    this.getContext().getString(R.string.insert_image_gone_title),
                    this.getContext().getString(R.string.insert_image_gone_body));
        } else {
            String var2 = Utilities.preInsertImage(this.getContext(), var1);
            this.getDoc().d(var2);
            if (!var1.equalsIgnoreCase(var2)) {
                this.addDeleteOnClose(var2);
            }

        }
    }

    public void doItalic() {
        SODoc var1 = this.mSession.getDoc();
        boolean var2 = !var1.getSelectionIsItalic();
        this.btnTextItalic.setSelected(var2);
        var1.setSelectionIsItalic(var2);
    }

    public boolean doKeyDown(int var1, KeyEvent var2) {
        boolean var3 = var2.isAltPressed();
        boolean var4 = var2.isCtrlPressed();
        boolean var5 = var2.isShiftPressed();
        BaseActivity var6 = (BaseActivity) this.getContext();
        switch (var2.getKeyCode()) {
            case 4:
                if (var6.onKeyDown(var1, var2)) {
                    var6.finish();
                } else {
                    this.onBackPressed();
                }

                return true;
            case 19:
                if (!this.inputViewHasFocus()) {
                    if (!var3 && !var4) {
                        this.y();
                    } else {
                        this.w();
                    }
                    return true;
                }
            case 20:
                if (!this.inputViewHasFocus()) {
                    if (!var3 && !var4) {
                        this.z();
                    } else {
                        this.x();
                    }
                    return true;
                }
            case 21:
            case 22:
                if (this.inputViewHasFocus()) {
                    this.onTyping();
                    this.doArrowKey(var2);
                    return true;
                }
            case 31:
                if (!this.inputViewHasFocus() || !var4 && !var3) {
                    break;
                }

                this.doCopy();
                return true;
            case 30:
                if (!this.inputViewHasFocus() || !var4 && !var3) {
                    break;
                }

                this.onTyping();
                this.doBold();
                return true;
            case 37:
                if (!this.inputViewHasFocus() || !var4 && !var3) {
                    break;
                }

                this.onTyping();
                this.doItalic();
                return true;
            case 47:
                if (var4 || var3) {
                    this.doSave();
                    return true;
                }
                break;
            case 49:
                if (!this.inputViewHasFocus() || !var4 && !var3) {
                    break;
                }

                this.onTyping();
                this.doUnderline();
                return true;
            case 50:
                if (!this.inputViewHasFocus() || !var4 && !var3) {
                    break;
                }

                this.onTyping();
                this.doPaste();
                return true;
            case 52:
                if (!this.inputViewHasFocus() || !var4 && !var3) {
                    break;
                }

                this.onTyping();
                this.doCut();
                return true;
            case 54:
                if (!var4 && !var3) {
                    break;
                }

                this.onTyping();
                if (var5) {
                    this.doRedo();
                } else {
                    this.doUndo();
                }
                return true;
            case 62:
                if (!this.inputViewHasFocus()) {
                    if (var5) {
                        this.w();
                    } else {
                        this.x();
                    }
                    return true;
                }
                break;
            case 66:
                if (this.inputViewHasFocus()) {
                    this.W = false;
                    if ((var2.getFlags() & 2) != 0) {
                        this.onTyping();
                        return true;
                    }
                }
                break;
            case 67:
                if (this.inputViewHasFocus()) {
                    this.onTyping();
                    this.getDoc().N();
                    return true;
                }
                return false;
        }
        if (this.inputViewHasFocus()) {
            char var7 = (char) var2.getUnicodeChar();
            if (var7 != 0) {
                this.onTyping();
                String var9 = String.valueOf(var7);
                this.getDoc().setSelectionText(var9, 0, true);
            }
        }
        return true;
    }

    public void doPaste() {
        this.mSession.getDoc().a(this.getContext(), this.getTargetPageNumber());
    }

    public void doRedo() {
        if (mSession != null) {
            int var1 = this.mSession.getDoc().getCurrentEdit();
            if (var1 < this.mSession.getDoc().getNumEdits()) {
                this.resetInputView();
                this.getDoc().clearSelection();
                this.mSession.getDoc().setCurrentEdit(var1 + 1);
            }
        }
    }

    public void doSave() {
        // Always open ChoosePath (set-path dialog) so user can choose folder + file
        // name.
        // In-place save is not used; Save always triggers Save As flow.
        this.a(false);
    }

    // public void doSelectAll() {
    // this.getDocView().selectTopLeft();
    // this.mSession.getDoc().processKeyCommand(6);
    // this.mSession.getDoc().processKeyCommand(15);
    // }

    public void doStrikethrough() {
        SODoc var1 = this.mSession.getDoc();
        boolean var2 = !var1.getSelectionIsLinethrough();
        this.btnTextStrikeTrough.setSelected(var2);
        var1.setSelectionIsLinethrough(var2);
    }

    public void doUnderline() {
        SODoc var1 = this.mSession.getDoc();
        boolean var2 = !var1.getSelectionIsUnderlined();
        this.btnTextUnder.setSelected(var2);
        var1.setSelectionIsUnderlined(var2);
    }

    public void doUndo() {
        if (this.mSession != null) {
            SODoc doc = mSession.getDoc();
            if (doc != null) {
                int currentEdit = doc.getCurrentEdit();
                if (currentEdit > 0) {
                    this.resetInputView();
                    getDoc().clearSelection();
                    this.mSession.getDoc().setCurrentEdit(currentEdit - 1);
                } else {
                    Toast.makeText(getContext(), getContext().getString(R.string.toast_no_undo_available),
                            Toast.LENGTH_SHORT).show();
                }
            } else {
                Log.e(NUIDocView.class.getName(), "doc is null");
            }
        } else {
            Log.e(NUIDocView.class.getName(), "mSession is null");
        }

        int var1 = this.mSession.getDoc().getCurrentEdit();
        if (var1 > 0) {
            this.resetInputView();
            this.getDoc().clearSelection();
            this.mSession.getDoc().setCurrentEdit(var1 - 1);
        }

    }

    public boolean documentHasBeenModified() {
        if (this.mIsSaved) {
            return false;
        }
        SODocSession var1 = this.mSession;
        boolean var2;
        var2 = var1 != null && var1.getDoc() != null && this.mSOFileState != null
                && (this.mSession.getDoc().getHasBeenModified() || this.mSOFileState.hasChanges());

        return var2;
    }

    public void endDocSession(boolean var1) {
        DocView var2 = this.mDocView;
        if (var2 != null) {
            var2.finish();
        }

        if (this.usePagesView()) {
            DocListPagesView var3 = this.mDocListPageViews;
            if (var3 != null) {
                var3.finish();
            }
        }

        SODocSession var4 = this.mSession;
        if (var4 != null) {
            var4.endSession(var1);
        }

        this.dismissProgressDialog();
    }

    protected void focusInputView() {
        if (!ConfigOptions.a().c()) {
            this.defocusInputView();
        } else {
            InputView var1 = this.inputView;
            if (var1 != null) {
                var1.setFocus();
            }

        }
    }

    @Override
    public int getBorderColor() {
        return ContextCompat.getColor(this.getContext(), R.color.editor_selected_page_border_color);
    }

    public SODoc getDoc() {
        SODocSession var1 = this.mSession;
        return var1 == null ? null : var1.getDoc();
    }

    public DocListPagesView getDocListPagesView() {
        return this.mDocListPageViews;
    }

    @Override

    public DocView getDocView() {
        return this.mDocView;
    }

    public InputView getInputView() {
        return this.inputView;
    }

    public boolean getIsComposing() {
        return this.W;
    }

    @Override
    public int getKeyboardHeight() {
        return this.mKeyboardHeight;
    }

    protected int getLayoutId() {
        return 0;
    }

    protected int getPageCount() {
        return this.mPageCount;
    }

    protected String getPageNumberText() {
        return (pageNumber + 1) + " / " + this.getPageCount();
    }

    public SODocSession getSession() {
        return this.mSession;
    }

    protected int getStartPage() {
        return this.RS;
    }

    protected int getTargetPageNumber() {
        DocPageView docPageView = this.getDocView().findPageContainingSelection();
        if (docPageView != null) {
            return docPageView.getPageNumber();
        } else {
            Rect var3 = new Rect();
            this.getDocView().getGlobalVisibleRect(var3);
            docPageView = this.getDocView().findPageViewContainingPoint((var3.left + var3.right) / 2,
                    (var3.top + var3.bottom) / 2, true);
            int var2 = 0;
            if (docPageView != null) {
                var2 = docPageView.getPageNumber();
            }
            return var2;
        }
    }

    protected void goBack() {

        boolean headerShow = this.headerContainer != null && this.headerContainer.getVisibility() == GONE;
        boolean bottomShow = this.bottomContainer != null && this.bottomContainer.getVisibility() == GONE;
        if (headerShow || bottomShow) {
            this.onFullScreenShow();
        } else {
            this.prepareToGoBack();
            if (this.documentHasBeenModified()) {
                this.activity().runOnUiThread(new Runnable() {
                    public void run() {
                        int var2 = R.string.editor_save;
                        if (NUIDocView.this.k != null) {
                            int var3 = NUIDocView.this.getContext().getResources().getIdentifier("secure_save_upper",
                                    "string", NUIDocView.this.getContext().getPackageName());
                            // var2 = var1;
                            if (var3 != 0) {
                                var2 = var3;
                            }
                        }
                        UnsavedChangesDialog unsavedChangesDialog = new UnsavedChangesDialog(
                                NUIDocView.this.activity(),
                                var2,
                                new UnsavedChangesDialog.OnOptionSelectedListener() {
                                    @Override
                                    public void onSave() {
                                        NUIDocView.this.preSaveQuestion(new Runnable() {
                                            public void run() {
                                                if (NUIDocView.this.k != null) {
                                                    NUIDocView.this.onCustomSaveButton();
                                                } else {
                                                    NUIDocView.this.a(true);
                                                }

                                            }
                                        }, new Runnable() {
                                            public void run() {
                                            }
                                        });
                                    }

                                    @Override
                                    public void onDiscard() {
                                        try {
                                            if (NUIDocView.this.mSOFileState != null) {
                                                String internalPath = NUIDocView.this.mSOFileState.getInternalPath();
                                                if (internalPath != null) {
                                                    File f = new File(internalPath);
                                                    if (f.exists()) f.delete();
                                                }
                                                String openedPath = NUIDocView.this.mSOFileState.getOpenedPath();
                                                if (openedPath != null && openedPath.contains("cache")) {
                                                    File f = new File(openedPath);
                                                    if (f.exists()) f.delete();
                                                }
                                                NUIDocView.this.mSOFileState.setHasChanges(false);
                                                NUIDocView.this.mSOFileState.closeFile();
                                            }
                                        } catch (Exception ignored) {}
                                        NUIDocView.this.setDocSaved(true);
                                        NUIDocView.this.e = Boolean.FALSE;
                                        NUIDocView.this.prefinish();
                                    }

                                    @Override
                                    public void onContinue() {
                                        // Do nothing
                                    }
                                });
                        unsavedChangesDialog.setCancelable(false);
                        unsavedChangesDialog.show();
                    }
                });
            } else {
                this.e = Boolean.FALSE;
                this.prefinish();
            }
        }

    }

    public void goToPage(int var1) {
        this.goToPage(var1, false);
    }

    public void goToPage(int var1, boolean var2) {
        this.mDocView.scrollToPage(var1, var2);
        if (this.usePagesView()) {
            this.mDocListPageViews.scrollToPage(var1, var2);
        }

    }

    protected void handleStartPage() {
        int var1 = this.getStartPage();
        if (this.getStartPage() > 0 && this.getPageCount() >= this.getStartPage()) {
            this.setStartPage(0);
            this.mDocView.setStartPage(var1);
            this.pageNumber = var1 - 1;
            this.setPageNumberText();
            this.mDocView.requestLayout();
        }

    }

    protected boolean hasRedo() {
        return true;
    }

    protected boolean hasSearch() {
        return true;
    }

    protected boolean hasUndo() {
        return true;
    }

    protected void hidePages() {
        RelativeLayout var1 = this.findViewById(R.id.pages_container);
        if (var1 != null && var1.getVisibility() != GONE) {
            if (this.mDocView != null) {
                this.mDocView.onHidePages();
            }
            var1.setVisibility(GONE);
        }

    }

    protected boolean inputViewHasFocus() {
        InputView var1 = this.inputView;
        return var1 != null && var1.hasFocus();
    }

    protected boolean isActivityActive() {
        return this.aa;
    }

    public boolean isFullScreen() {
        return this.mConfigOptions.A() && this.aw;
    }

    public boolean isLandscapePhone() {
        boolean var1;
        var1 = this.an == 2 && Utilities.isPhoneDevice(this.getContext());
        return var1;
    }

    public boolean isKeyboardVisible() {
        return this.keyboardShown;
    }

    public boolean isPageListVisible() {
        RelativeLayout var1 = this.findViewById(R.id.pages_container);
        return var1 != null && var1.getVisibility() == VISIBLE;
    }

    protected boolean isSearchVisible() {
        View var1 = this.findViewById(R.id.et_search_text);
        return var1 != null && var1.getVisibility() == VISIBLE && var1.isShown();
    }

    protected void layoutAfterPageLoad() {
        this.layoutNow();
    }

    @Override
    public void layoutNow() {
        DocView docView = this.mDocView;
        if (docView != null) {
            docView.layoutNow();
        }

        if (this.mDocListPageViews != null && this.usePagesView() && this.isPageListVisible()) {
            this.mDocListPageViews.layoutNow();
        }

    }

    public void onActivityResult(int var1, int var2, Intent var3) {
        SODataLeakHandlers var4 = this.n;
        if (var4 != null) {
            var4.onActivityResult(var1, var2, var3);
        } else {
            throw new UnsupportedOperationException();
        }
    }

    public void onAlignCenterButton() {
        this.mSession.getDoc().E();
    }

    public void onAlignJustifyButton() {
        this.mSession.getDoc().G();
    }

    public void onAlignLeftButton() {
        this.mSession.getDoc().D();
    }

    public void onAlignRightButton() {
        this.mSession.getDoc().F();
    }

    public void onBackPressed() {
        if (this.documentHasBeenModified()) {
            this.goBack();
            return;
        }
        if (isEditingActive()) {
            if (this.btnCloseEdit != null) {
                this.btnCloseEdit.performClick();
                return;
            }
        }
        this.goBack();
    }

    protected void onShowKeyBoard(Runnable runnable) {
        boolean isKeyBoardShow;
        isKeyBoardShow = this.getKeyboardHeight() > 0;
        label29: {
            Utilities.showKeyboard(this.getContext());
            if (isKeyBoardShow) {
                break label29;
            }
            this.mRunnable = runnable;
            return;
        }

        runnable.run();
    }

    public void changeOrientationOnClick() {
        int currentOrientation = getResources().getConfiguration().orientation;

        if (currentOrientation == Configuration.ORIENTATION_PORTRAIT) {
            this.activity().setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
        } else {
            this.activity().setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
        }
    }

    private void setupFastScroller(RelativeLayout docInnerContainer) {
        if (docInnerContainer == null) {
            return;
        }

        final float density = getResources().getDisplayMetrics().density;
        int scrollerWidth = (int) (36 * density);

        fastScrollerLayout = new RelativeLayout(getContext());
        RelativeLayout.LayoutParams containerParams = new RelativeLayout.LayoutParams(
                scrollerWidth,
                ViewGroup.LayoutParams.MATCH_PARENT
        );
        containerParams.addRule(RelativeLayout.ALIGN_PARENT_RIGHT);
        containerParams.addRule(RelativeLayout.ALIGN_PARENT_END);
        fastScrollerLayout.setLayoutParams(containerParams);
        fastScrollerLayout.setClipChildren(false);
        fastScrollerLayout.setClipToPadding(false);

        // Track
        View scrollerTrack = new View(getContext());
        int trackWidth = (int) (3 * density);
        RelativeLayout.LayoutParams trackParams = new RelativeLayout.LayoutParams(
                trackWidth,
                ViewGroup.LayoutParams.MATCH_PARENT
        );
        trackParams.addRule(RelativeLayout.ALIGN_PARENT_RIGHT);
        trackParams.addRule(RelativeLayout.ALIGN_PARENT_END);
        trackParams.rightMargin = (int) (6 * density);
        trackParams.topMargin = (int) (8 * density);
        trackParams.bottomMargin = (int) (8 * density);
        scrollerTrack.setLayoutParams(trackParams);
        GradientDrawable trackBg = new GradientDrawable();
        trackBg.setCornerRadius(1.5f * density);
        trackBg.setColor(0x15000000);
        scrollerTrack.setBackground(trackBg);
        fastScrollerLayout.addView(scrollerTrack);

        // Thumb container
        int thumbHeight = (int) (48 * density);
        final FrameLayout thumbContainer = new FrameLayout(getContext());
        RelativeLayout.LayoutParams thumbParams = new RelativeLayout.LayoutParams(
                scrollerWidth,
                thumbHeight
        );
        thumbParams.addRule(RelativeLayout.ALIGN_PARENT_RIGHT);
        thumbParams.addRule(RelativeLayout.ALIGN_PARENT_END);
        thumbContainer.setLayoutParams(thumbParams);

        // Visible thumb pill
        View thumbPill = new View(getContext());
        int pillWidth = (int) (5 * density);
        int pillHeight = (int) (36 * density);
        FrameLayout.LayoutParams pillParams = new FrameLayout.LayoutParams(
                pillWidth,
                pillHeight
        );
        pillParams.gravity = Gravity.CENTER_VERTICAL | Gravity.END;
        pillParams.rightMargin = (int) (5 * density);
        thumbPill.setLayoutParams(pillParams);
        final GradientDrawable pillBg = new GradientDrawable();
        pillBg.setCornerRadius(2.5f * density);
        pillBg.setColor(0x99555555);
        thumbPill.setBackground(pillBg);
        thumbContainer.addView(thumbPill);

        fastScrollerThumb = thumbContainer;
        fastScrollerThumb.setAlpha(0.0f);
        fastScrollerLayout.addView(fastScrollerThumb);

        // Floating page bubble indicator
        fastScrollerBubble = new TextView(getContext());
        RelativeLayout.LayoutParams bubbleParams = new RelativeLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        bubbleParams.addRule(RelativeLayout.ALIGN_PARENT_RIGHT);
        bubbleParams.addRule(RelativeLayout.ALIGN_PARENT_END);
        bubbleParams.rightMargin = (int) (42 * density);
        fastScrollerBubble.setLayoutParams(bubbleParams);
        fastScrollerBubble.setTextColor(0xFFFFFFFF);
        fastScrollerBubble.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        fastScrollerBubble.setTypeface(Typeface.DEFAULT_BOLD);
        int padH = (int) (10 * density);
        int padV = (int) (5 * density);
        fastScrollerBubble.setPadding(padH, padV, padH, padV);
        GradientDrawable bubbleBg = new GradientDrawable();
        bubbleBg.setCornerRadius(14 * density);
        bubbleBg.setColor(0xDD222222);
        fastScrollerBubble.setBackground(bubbleBg);
        fastScrollerBubble.setVisibility(GONE);
        fastScrollerLayout.addView(fastScrollerBubble);

        docInnerContainer.addView(fastScrollerLayout);

        fastScrollerLayout.setOnTouchListener(new OnTouchListener() {
            @Override
            public boolean onTouch(View v, android.view.MotionEvent event) {
                final int totalPages = getPageCount();
                int totalHeight = (mDocView != null && mDocView.mAllPagesRect != null) ? mDocView.mAllPagesRect.height() : 0;
                int visibleHeight = mDocView != null ? mDocView.getHeight() : 0;
                int maxScroll = totalHeight - visibleHeight;

                if (totalPages <= 1 && maxScroll <= 0) {
                    return false;
                }

                int trackH = fastScrollerLayout.getHeight();
                int thumbH = fastScrollerThumb.getHeight();
                if (trackH <= thumbH) return false;

                switch (event.getAction()) {
                    case android.view.MotionEvent.ACTION_DOWN:
                        isDraggingFastScroller = true;
                        fastScrollerHandler.removeCallbacks(hideFastScrollerRunnable);
                        fastScrollerThumb.animate().cancel();
                        fastScrollerThumb.setAlpha(1.0f);
                        pillBg.setColor(0xFF2196F3);
                        fastScrollerBubble.setVisibility(VISIBLE);
                        // fall-through
                    case android.view.MotionEvent.ACTION_MOVE: {
                        float y = event.getY();
                        float clampY = Math.max(0, Math.min(y - thumbH / 2f, trackH - thumbH));
                        fastScrollerThumb.setTranslationY(clampY);

                        float progress = clampY / (float) (trackH - thumbH);
                        float bubbleY = Math.max(0, Math.min(clampY + (thumbH - fastScrollerBubble.getHeight()) / 2f, trackH - fastScrollerBubble.getHeight()));
                        fastScrollerBubble.setTranslationY(bubbleY);

                        int targetPage = Math.min(totalPages - 1, Math.max(0, Math.round(progress * (totalPages - 1))));
                        fastScrollerBubble.setText(String.format(Locale.getDefault(), "%d / %d", targetPage + 1, totalPages));

                        if (maxScroll > 0) {
                            int targetY = (int) (progress * maxScroll);
                            mDocView.scrollTo(mDocView.getScrollX(), targetY);
                        } else if (mDocView != null) {
                            mDocView.scrollToPage(targetPage, false);
                        }
                        return true;
                    }
                    case android.view.MotionEvent.ACTION_UP:
                    case android.view.MotionEvent.ACTION_CANCEL: {
                        isDraggingFastScroller = false;
                        pillBg.setColor(0x99555555);
                        float finalProgress = fastScrollerThumb.getTranslationY() / (float) (trackH - thumbH);
                        int finalPage = Math.min(totalPages - 1, Math.max(0, Math.round(finalProgress * (totalPages - 1))));
                        if (mDocView != null) {
                            mDocView.scrollToPage(finalPage, false);
                            triggerRender();
                        }
                        fastScrollerBubble.setVisibility(GONE);
                        fastScrollerHandler.removeCallbacks(hideFastScrollerRunnable);
                        fastScrollerHandler.postDelayed(hideFastScrollerRunnable, 1500L);
                        return true;
                    }
                }
                return false;
            }
        });

        mDocView.getViewTreeObserver().addOnScrollChangedListener(new ViewTreeObserver.OnScrollChangedListener() {
            @Override
            public void onScrollChanged() {
                updateFastScrollerPosition();
            }
        });
    }

    public void updateFastScrollerPosition() {
        if (fastScrollerLayout == null || fastScrollerThumb == null || isDraggingFastScroller) {
            return;
        }

        int totalPages = getPageCount();
        int totalHeight = (mDocView != null && mDocView.mAllPagesRect != null) ? mDocView.mAllPagesRect.height() : 0;
        int visibleHeight = mDocView != null ? mDocView.getHeight() : 0;
        int maxScroll = totalHeight - visibleHeight;

        if (totalPages <= 1 && maxScroll <= 0) {
            fastScrollerLayout.setVisibility(GONE);
            return;
        }

        fastScrollerLayout.setVisibility(VISIBLE);
        int trackH = fastScrollerLayout.getHeight();
        int thumbH = fastScrollerThumb.getHeight();
        if (trackH <= thumbH) {
            return;
        }

        float progress;
        if (maxScroll > 0) {
            int scrollY = mDocView != null ? mDocView.getScrollY() : 0;
            progress = Math.max(0f, Math.min(1f, (float) scrollY / (float) maxScroll));
        } else if (totalPages > 1) {
            int curPage = mDocView != null ? mDocView.getMostVisiblePage() : pageNumber;
            progress = Math.max(0f, Math.min(1f, (float) curPage / (float) (totalPages - 1)));
        } else {
            progress = 0f;
        }

        float targetY = progress * (trackH - thumbH);
        fastScrollerThumb.setTranslationY(targetY);

        fastScrollerThumb.animate().cancel();
        fastScrollerThumb.setAlpha(1.0f);
        fastScrollerHandler.removeCallbacks(hideFastScrollerRunnable);
        fastScrollerHandler.postDelayed(hideFastScrollerRunnable, 1500L);
    }

    public void setEnableBottomBtn(boolean enable) {
        if (this.btnRotateTab != null) this.btnRotateTab.setEnable(enable);
        if (this.btnEditTab != null) this.btnEditTab.setEnable(enable);
        if (this.btnSearchTab != null) this.btnSearchTab.setEnable(enable);
        if (this.btnThumbnailTab != null) this.btnThumbnailTab.setEnable(enable);
    }

    @Override
    public void onClick(View var1) {
        if (var1 == null || this.mFinished) {
            return;
        }
        {
            if (var1 == this.btnClearSearchText) {
                NUIDocView.this.edtSearchTextInput.setText("");
                NUIDocView.this.clearSearchResultHighlight();
                onSelectionChanged();
                hidePages();
                layoutNow();
            }
            if (var1 == this.btnFullScreen) {
                // if (headerContainer.getVisibility() == VISIBLE) {
                // this.onFullScreenHide();
                // } else {
                // this.onFullScreenShow();
                // }
                if (isFullScreen) {
                    this.onFullScreenHide();
                    isFullScreen = false;

                } else {
                    this.onFullScreenShow();
                    isFullScreen = true;

                }
            }
            if (var1 == this.btnThumbnailTab) {
                if (!this.isDocViewReady()) {
                    return;
                }
                onSelectionChanged();
                RelativeLayout thumbnailContainer = this.findViewById(R.id.pages_container);
                if (thumbnailContainer != null && thumbnailContainer.getVisibility() != VISIBLE) {
                    if (this.btnThumbnailTab != null) this.btnThumbnailTab.setSelected(true);
                    if (this.btnRotateTab != null) this.btnRotateTab.setSelected(false);
                    if (this.btnEditTab != null) this.btnEditTab.setSelected(false);
                    if (this.btnSearchTab != null) this.btnSearchTab.setSelected(false);
                    if (this.isDocViewReady()) {
                        final int var2 = this.mDocView.getMostVisiblePage();
                        this.mDocView.onShowPages();
                        thumbnailContainer.setVisibility(VISIBLE);
                        final ViewTreeObserver var3 = this.mDocView.getViewTreeObserver();
                        if (var3 != null && var3.isAlive()) {
                            var3.addOnGlobalLayoutListener(new OnGlobalLayoutListener() {
                                public void onGlobalLayout() {
                                    if (var3.isAlive()) {
                                        var3.removeOnGlobalLayoutListener(this);
                                    }
                                    if (NUIDocView.this.mDocListPageViews != null && !NUIDocView.this.mFinished) {
                                        NUIDocView.this.mDocListPageViews.setCurrentPage(var2);
                                        NUIDocView.this.mDocListPageViews.scrollToPage(var2, false);
                                        NUIDocView.this.mDocListPageViews.fitToColumns();
                                        NUIDocView.this.mDocListPageViews.layoutNow();
                                    }
                                }
                            });
                        }
                    }
                } else if (thumbnailContainer != null && thumbnailContainer.getVisibility() != GONE) {
                    if (this.btnThumbnailTab != null) this.btnThumbnailTab.setSelected(false);
                    if (this.mDocView != null) {
                        this.mDocView.onHidePages();
                    }
                    thumbnailContainer.setVisibility(GONE);
                }
                layoutNow();
            }
            if (var1 == this.btnEditTab) {
                if (this.btnEditTab != null) this.btnEditTab.setSelected(true);
                if (this.btnRotateTab != null) this.btnRotateTab.setSelected(false);
                if (this.btnSearchTab != null) this.btnSearchTab.setSelected(false);
                if (this.btnThumbnailTab != null) this.btnThumbnailTab.setSelected(false);
                activity().runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        NUIDocView.this.h();

                        onSelectionChanged();
                        bottomToolBar.setClickable(false);
                        bottomToolBar.setFocusable(false);
                        NUIDocView.this.setEnableBottomBtn(false);
                        if (headerContainer != null) headerContainer.setVisibility(VISIBLE);
                        if (bottomContainer != null) bottomContainer.setVisibility(VISIBLE);
                        isFullScreen = true;
                        bottomToolBarEdit.setVisibility(VISIBLE);
                        toolbarSearchContainer.setVisibility(GONE);
                        toolbarContainer.setVisibility(GONE);
                        toolbarEditContainer.setVisibility(VISIBLE);
                        layoutNow();
                    }
                });

            }
            if (var1 == this.btnSearchTab) {
                if (this.btnSearchTab != null) this.btnSearchTab.setSelected(true);
                if (this.btnRotateTab != null) this.btnRotateTab.setSelected(false);
                if (this.btnEditTab != null) this.btnEditTab.setSelected(false);
                if (this.btnThumbnailTab != null) this.btnThumbnailTab.setSelected(false);
                this.activity().runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        onSelectionChanged();

                        hidePages();
                        Utilities.showKeyboard(NUIDocView.this.getContext());
                        NUIDocView.this.searchBackForwardContainer.setVisibility(VISIBLE);
                        NUIDocView.this.undoForwardContainer.setVisibility(GONE);
                        NUIDocView.this.toolbarContainer.setVisibility(GONE);
                        NUIDocView.this.toolbarSearchContainer.setVisibility(VISIBLE);
                        NUIDocView.this.edtSearchTextInput.getText().clear();
                        NUIDocView.this.edtSearchTextInput.requestFocus();
                        layoutNow();
                    }
                });
            }
            if (var1 == this.btnRotateTab) {
                if (this.btnRotateTab != null) this.btnRotateTab.setSelected(true);
                if (this.btnEditTab != null) this.btnEditTab.setSelected(false);
                if (this.btnSearchTab != null) this.btnSearchTab.setSelected(false);
                if (this.btnThumbnailTab != null) this.btnThumbnailTab.setSelected(false);
                NUIDocView.this.h();
                this.changeOrientationOnClick();
                onSelectionChanged();
                hidePages();
                layoutNow();
            }
            if (var1 == this.tvCancelSearch) {
                if (this.btnSearchTab != null) this.btnSearchTab.setSelected(false);
                SODoc doc = this.getDoc();
                if (doc != null && doc.p()) {
                    doc.cancelSearch();
                }
                this.v();
                this.clearSearchResultHighlight();
                final Activity act = this.activity();
                if (act != null) {
                    act.runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            NUIDocView.this.h();
                            if (NUIDocView.this.edtSearchTextInput != null) {
                                NUIDocView.this.edtSearchTextInput.setText("");
                            }
                            NUIDocView.this.toolbarContainer.setVisibility(VISIBLE);
                            NUIDocView.this.toolbarSearchContainer.setVisibility(GONE);
                            NUIDocView.this.searchBackForwardContainer.setVisibility(GONE);
                            NUIDocView.this.undoForwardContainer.setVisibility(VISIBLE);
                        }
                    });
                }
            }
            if (var1 == this.btnCloseEdit) {
                setEditingSelection(false);
                if (this.btnEditTab != null) this.btnEditTab.setSelected(false);
                activity().runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        NUIDocView.this.toolbarContainer.setVisibility(VISIBLE);
                        bottomToolBar.setVisibility(VISIBLE);
                        bottomToolBar.setFocusable(true);
                        bottomToolBar.setClickable(true);
                        bottomToolBarEdit.setVisibility(GONE);
                        NUIDocView.this.setEnableBottomBtn(true);
                        toolbarSearchContainer.setVisibility(GONE);
                        toolbarEditContainer.setVisibility(GONE);
                        clearActiveSelection(true);
                        layoutNow();
                    }
                });
            }
            if (var1 == this.btnSaveEdit) {
                this.onSaveButton();
                setEditingSelection(false);
                clearActiveSelection(true);
            }

            if (var1 == this.btnSave) {
                this.onSaveButton();
            }

            if (var1 == this.btnSaveAsPdf) {
                this.onSavePDFButton();
            }

            if (var1 == this.btnPrint) {
                this.onPrintButton();
            }

            if (var1 == this.btnFontUp) {
                this.onFontUpButton();
            }

            if (var1 == this.btnFontDown) {
                this.onFontDownButton();
            }

            if (var1 == this.btnTextColor) {
                if (llTextColorContainer.getVisibility() == View.VISIBLE) {
                    Utils.showHideView(getContext(), llTextColorContainer, false, R.dimen.cm_dp_44);
                    btnTextColor.setChoose(false);
                    btnTextBg.setEnable(true);

                } else {
                    Utils.showHideView(getContext(), llTextColorContainer, true, R.dimen.cm_dp_44);
                    btnTextColor.setChoose(true);
                    btnTextBg.setEnable(false);
                }

            }
            if (var1 == this.btnTextBg) {
                if (llBgColorContainer.getVisibility() == VISIBLE) {
                    Utils.showHideView(getContext(), llBgColorContainer, false, R.dimen.cm_dp_44);
                    btnTextBg.setChoose(false);
                    btnTextColor.setEnable(true);

                } else {
                    Utils.showHideView(getContext(), llBgColorContainer, true, R.dimen.cm_dp_44);
                    btnTextBg.setChoose(true);
                    btnTextColor.setEnable(false);
                }
            }

            if (var1 == this.btnCut) {
                this.onCutButton();
            }

            if (var1 == this.btnCopy) {
                this.onCopyButton();
            }

            if (var1 == this.btnPaste) {
                this.onPasteButton();
            }

            if (var1 == this.btnTextBold) {
                this.doBold();
            }

            if (var1 == this.btnTextItalic) {
                this.doItalic();
            }

            if (var1 == this.btnTextUnder) {
                this.doUnderline();
            }

            if (var1 == this.btnTextStrikeTrough) {
                this.doStrikethrough();
            }

            if (var1 == this.btnListBullets) {
                this.onListBulletsButton();
            }

            if (var1 == this.btnListNumbers) {
                this.onListNumbersButton();
            }

            if (var1 == this.btnAlignLeft) {
                this.onAlignLeftButton();
            }

            if (var1 == this.btnAlignCenter) {
                this.onAlignCenterButton();
            }

            if (var1 == this.btnAlignRight) {
                this.onAlignRightButton();
            }

            if (var1 == this.btnAlignJustify) {
                this.onAlignJustifyButton();
            }

            if (var1 == this.btnIndentIncrease) {
                this.onIndentIncreaseButton();
            }

            if (var1 == this.btnIndentDecrease) {
                this.onIndentDecreaseButton();
            }

            if (var1 == this.btnUndo) {
                this.onUndoButton(var1);

            }
            if (var1 == this.btnRedo) {
                this.onRedoButton(var1);

            }
            if (var1 == this.btnSearchNext) {
                this.onSearchNext();
            }
            if (var1 == this.btnSearchPrevious) {
                this.onSearchPrevious();
            }
            if (var1 == this.btnBack) {
                this.goBack();
            }
            if (var1 == this.btnInsertImage) {
                this.onInsertImageButton();
            }
            if (var1 == this.btnInsertPhoto) {
                this.onAddCameraClicked();
            }
        }
    }

    public void onConfigurationChange(Configuration var1) {
        if (var1 != null && var1.keyboard != this.V) {
            this.resetInputView();
            this.V = var1.keyboard;
        }

        DocView var2 = this.mDocView;
        if (var2 != null) {
            var2.onConfigurationChange();
        }

        if (this.usePagesView()) {
            DocListPagesView var3 = this.mDocListPageViews;
            if (var3 != null) {
                var3.onConfigurationChange();
            }
        }

    }

    public void onCopyButton() {
        this.doCopy();
    }

    public void onCustomSaveButton() {
        if (this.n != null) {
            this.preSaveQuestion(new Runnable() {
                public void run() {
                    String var1 = NUIDocView.this.mSOFileState.getUserPath();
                    String var2 = var1;
                    if (var1 == null) {
                        var2 = NUIDocView.this.mSOFileState.getOpenedPath();
                    }

                    File var8 = new File(var2);
                    NUIDocView.this.preSave();

                    try {
                        SODataLeakHandlers var10 = NUIDocView.this.n;
                        String var3 = var8.getName();
                        SODoc var9 = NUIDocView.this.mSession.getDoc();
                        String var4 = NUIDocView.this.k;
                        SOCustomSaveComplete var5 = new SOCustomSaveComplete() {
                            public void onComplete(int var1, String var2, boolean var3) {
                                NUIDocView.this.mSOFileState.setHasChanges(false);
                                if (var1 == 0) {
                                    NUIDocView.this.mSOFileState.setHasChanges(false);
                                    NUIDocView.this.setDocSaved(true);
                                    NUIDocView.this.mIsSaving = true;
                                }

                                if (var3) {
                                    NUIDocView.this.prefinish();
                                }

                            }
                        };
                        var10.customSaveHandler(var3, var9, var4, var5);
                    } catch (UnsupportedOperationException | IOException var6) {
                        var6.printStackTrace();
                    }
                }
            }, new Runnable() {
                public void run() {
                }
            });
        }

    }

    public void onCutButton() {
        this.doCut();
    }

    public void onDestroy() {
        this.q();
        for (int var1 = 0; var1 < this.ai.size(); ++var1) {
            com.artifex.solib.a.e(this.ai.get(var1));
        }

        this.ai.clear();

        SODataLeakHandlers var2 = this.n;
        if (var2 != null) {
            var2.finaliseDataLeakHandlers();
        }

    }

    protected void onDeviceSizeChange() {
        int var3;
        Resources var5;
        if (Utilities.isPhoneDevice(this.activity())) {
            this.scaleHeader();
            var5 = this.getContext().getResources();
            var3 = R.dimen.sodk_editor_after_back_button_phone;
        } else {
            var5 = this.getContext().getResources();
            var3 = R.dimen.sodk_editor_after_back_button;
        }

        var3 = (int) var5.getDimension(var3);
    }

    protected void onDocCompleted() {
        this.dismissProgressDialog();
        if (!this.mFinished) {
            int var1 = this.mSession.getDoc().r();
            this.mPageCount = var1;
            this.mAdapter.setCount(var1);
            this.layoutNow();
            if (com.artifex.solib.k.e(this.activity())) {
                String var2 = Utilities.getStringPreference(Utilities.getPreferencesObject(this.activity(), "general"),
                        "DocAuthKey", Utilities.getApplicationName(this.activity()));
                this.mSession.getDoc().setAuthor(var2);
            }

        }
    }

    public void onFontDownButton() {
        double var2 = this.mSession.getDoc().getSelectionFontSize();
        if ((int) var2 > 6) {
            this.mSession.getDoc().setSelectionFontSize(var2 - 1.0D);
        }
    }

    public void onFontUpButton() {
        double var2 = this.mSession.getDoc().getSelectionFontSize();
        if ((int) var2 < 72) {
            this.mSession.getDoc().setSelectionFontSize(var2 + 1.0D);
        }
    }

    protected void onFullScreenHide() {
        this.findViewById(R.id.header).setVisibility(GONE);
        this.findViewById(R.id.bottom_container).setVisibility(GONE);
        this.findViewById(R.id.shadow_bottom).setVisibility(GONE);
        View banner = this.findViewById(R.id.banner_ad_container);
        if (banner != null) {
            banner.setVisibility(GONE);
        }

        this.hidePages();
        this.layoutNow();

    }

    protected void onFullScreenShow() {
        this.findViewById(R.id.header).setVisibility(VISIBLE);
        this.findViewById(R.id.bottom_container).setVisibility(VISIBLE);
        this.findViewById(R.id.shadow_bottom).setVisibility(VISIBLE);
        View banner = this.findViewById(R.id.banner_ad_container);
        if (banner != null) {
            banner.setVisibility(VISIBLE);
        }
        this.hidePages();
        this.layoutNow();
    }

    public void onIndentDecreaseButton() {
        int[] var2 = this.mSession.getDoc().getIndentationLevel();
        if (var2 != null && var2[0] > 0) {
            this.mSession.getDoc().setIndentationLevel(var2[0] - 1);
        }

    }

    public void onIndentIncreaseButton() {
        int[] var2 = this.mSession.getDoc().getIndentationLevel();
        if (var2 != null && var2[0] < var2[1]) {
            this.mSession.getDoc().setIndentationLevel(var2[0] + 1);
        }

    }

    public void onInsertImageButton() {
        this.onHideKeyBoard(new Runnable() {
            public void run() {
                if (NUIDocView.this.n != null) {
                    try {
                        NUIDocView.this.n.insertImageHandler(NUIDocView.this);
                    } catch (UnsupportedOperationException var2) {
                        var2.printStackTrace();
                    }

                } else {
                    throw new UnsupportedOperationException();
                }
            }
        });
    }

    public void onAddCameraClicked() {
        String[] permissions = { Manifest.permission.CAMERA };
        List<String> permissionsToRequest = new ArrayList<>();
        for (String permission : permissions) {
            if (ActivityCompat.checkSelfPermission(activity(), permission) != PackageManager.PERMISSION_GRANTED) {
                permissionsToRequest.add(permission);
            }
        }
        if (!permissionsToRequest.isEmpty()) {
            ActivityCompat.requestPermissions(activity(), permissionsToRequest.toArray(new String[0]),
                    ViewOfficeActivity.REQUEST_CAMERA_PERMISSION_CODE);
        } else {
            onInsertPhotoButton();
        }
    }

    public void onInsertPhotoButton() {
        this.onHideKeyBoard(new Runnable() {
            public void run() {
                if (NUIDocView.this.n != null) {
                    try {
                        NUIDocView.this.n.insertPhotoHandler(NUIDocView.this);
                    } catch (UnsupportedOperationException var2) {
                        var2.printStackTrace();
                    }
                } else {
                    throw new UnsupportedOperationException();
                }
            }
        });
    }

    public boolean onKeyPreIme(int var1, KeyEvent var2) {
        BaseActivity var3 = (BaseActivity) this.getContext();
        if (!var3.isSlideShow()) {
            View var4 = var3.getCurrentFocus();
            if (var4 != null && var2.getKeyCode() == 4) {
                var4.clearFocus();
                Utilities.hideKeyboard(this.getContext());
                return true;
            }
        }

        return super.onKeyPreIme(var1, var2);
    }

    public void onLayoutChanged() {
        SODocSession var1 = this.mSession;
        if (var1 != null && var1.getDoc() != null && !this.mFinished) {
            this.mDocView.onLayoutChanged();
        }

    }

    public void onListBulletsButton() {
        EditBtn var2;
        if (this.btnListBullets.isSelected()) {
            var2 = this.btnListBullets;
        } else {
            this.btnListBullets.setSelected(true);
            var2 = this.btnListNumbers;

        }

        var2.setSelected(false);
        this.n();
    }

    public void onListNumbersButton() {
        EditBtn var2;
        if (this.btnListNumbers.isSelected()) {
            var2 = this.btnListNumbers;
        } else {
            this.btnListNumbers.setSelected(true);
            var2 = this.btnListBullets;
        }

        var2.setSelected(false);
        this.n();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        this.a();
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
    }

    protected void onOrientationChange() {
        if (this.btnRotateTab != null) {
            this.btnRotateTab.setSelected(false);
        }
        if (this.mDocView != null) {
            this.mDocView.onOrientationChange();
            this.mDocView.layoutNow();
        }
        if (this.usePagesView() && this.mDocListPageViews != null) {
            this.mDocListPageViews.onOrientationChange();
            this.mDocListPageViews.layoutNow();
        }

        if (!this.isFullScreen()) {
            this.showUI(!this.keyboardShown);
        }

        this.onDeviceSizeChange();
        this.updateFastScrollerPosition();
        this.post(new Runnable() {
            @Override
            public void run() {
                if (NUIDocView.this.mDocView != null) {
                    NUIDocView.this.mDocView.layoutNow();
                    NUIDocView.this.triggerRender();
                    NUIDocView.this.updateFastScrollerPosition();
                }
            }
        });
    }

    protected void onPageLoaded(int var1) {
        this.dismissProgressDialog();
        int var2 = this.mPageCount;
        boolean var3 = false;
        boolean var7;
        var7 = var2 == 0;

        this.mPageCount = var1;
        if (this.m == null) {
            this.k();
        }
        if (var7) {
            this.updateUIAppearance();
        }

        var2 = this.mAdapter.getCount();
        int var5 = this.mPageCount;
        boolean var6 = var3;
        if (var5 != var2) {
            var6 = true;
        }

        if (var5 < var2) {
            this.mDocView.removeAllViewsInLayout();
            if (this.usePagesView()) {
                this.mDocListPageViews.removeAllViewsInLayout();
            }
        }

        this.mAdapter.setCount(this.mPageCount);
        if (var6) {
            final ViewTreeObserver var8 = this.getViewTreeObserver();
            var8.addOnGlobalLayoutListener(new OnGlobalLayoutListener() {
                public void onGlobalLayout() {
                    var8.removeOnGlobalLayoutListener(this);
                    if (!NUIDocView.this.mFinished) {
                        if (NUIDocView.this.mDocView.getReflowMode()) {
                            NUIDocView.this.onReflowScale();
                        } else {
                            NUIDocView.this.mDocView.scrollSelectionIntoView();
                        }

                    }
                }
            });
            this.layoutAfterPageLoad();
        } else {
            this.g();
        }

        this.handleStartPage();
        if (!this.ap) {
            this.ap = true;
            (new Handler()).postDelayed(new Runnable() {
                public void run() {
                    NUIDocView.this.setPageNumberText();
                    NUIDocView.this.ap = false;
                }
            }, 1000L);
        }
        this.updateFastScrollerPosition();
    }

    public void onPasteButton() {
        this.doPaste();
    }

    public void onPause() {
        this.onPauseCommon();
        DocView var1 = this.mDocView;
        if (var1 == null || !var1.finished()) {
            if (this.mSOFileState != null) {
                var1 = this.mDocView;
                if (var1 != null && var1.getDoc() != null && this.n != null) {
                    SODoc var2 = this.mDocView.getDoc();
                    this.n.pauseHandler(var2, var2.getHasBeenModified());
                }
            }

        }
    }

    protected void onPauseCommon() {
        this.aa = false;
        this.resetInputView();
    }

    public void onPrintButton() {
        SODataLeakHandlers dataLeakHandlers = this.n;
        if (dataLeakHandlers != null) {
            if (this.mSession != null) {
                try {
                    dataLeakHandlers.printHandler(this.mSession.getDoc());
                } catch (UnsupportedOperationException var2) {
                    var2.printStackTrace();
                }
            } else {
                System.err.println("Error: SODocSession is not initialized.");
            }
        } else {
            throw new UnsupportedOperationException();
        }
    }

    public void onRedoButton(View var1) {
        this.doRedo();
    }

    public void onReflowScale() {
        this.mDocView.onReflowScale();
        if (this.usePagesView()) {
            this.mDocListPageViews.onReflowScale();
        }

    }

    public void onResume() {
        this.onResumeCommon();
        this.mKeyboardHeight = 0;
        this.onShowKeyboard(false);
        SOFileState var1 = SOFileState.getAutoOpen(this.getContext());
        if (var1 != null && this.mSOFileState != null && var1.getLastAccess() > this.mSOFileState.getLastAccess()) {
            this.mSOFileState.setHasChanges(var1.hasChanges());
        }

        SOFileState.clearAutoOpen(this.getContext());
        SODataLeakHandlers var2 = this.n;
        if (var2 != null) {
            var2.doInsert();
        }

    }

    protected void onResumeCommon() {
        mNUIDocView = this;
        String var1 = this.l;
        if (var1 != null) {
            this.a(var1);
            this.s();
        }

        if (this.au) {
            this.au = false;
            this.getDoc().a(true);
            this.reloadFile();
        }

        this.aa = true;
        this.focusInputView();
        DocView var2 = this.getDocView();
        if (var2 != null) {
            var2.forceLayout();
        }

        if (this.usePagesView()) {
            DocListPagesView var3 = this.getDocListPagesView();
            if (var3 != null) {
                var3.forceLayout();
            }
        }

    }

    public void onSaveButton() {
        if (mSOFileState == null || mSession == null || mSession.getDoc() == null) {
            Log.e("NUIDocView", "Cannot save: mSOFileState or mSession/Doc is null");
            return;
        }
        this.preSave();
        this.doSave();
    }

    public void onSavePDFButton() {
        if (this.n != null) {
            if (mSOFileState == null || mSession == null || mSession.getDoc() == null) {
                Log.e("NUIDocView", "Cannot save as PDF: mSOFileState or mSession/Doc is null");
                return;
            }
            try {
                if (mSOFileState != null) {
                    File var3 = new File(this.mSOFileState.getOpenedPath());
                    this.n.saveAsPdfHandler(var3.getName(), this.mSession.getDoc());
                }
            } catch (UnsupportedOperationException var2) {
                var2.printStackTrace();
            }
        } else {
            throw new UnsupportedOperationException();
        }
    }

    protected void onSearch() {
        this.mCurrentSearchPage = -1;
        this.mCurrentSearchRect = null;
        this.mSearchDirection = 0;
        this.mIsSearching = false;
        this.stopSearchTimeout();
        this.searchBackForwardContainer.setVisibility(VISIBLE);
        this.undoForwardContainer.setVisibility(GONE);
        this.toolbarContainer.setVisibility(GONE);
        this.toolbarSearchContainer.setVisibility(VISIBLE);
        this.edtSearchTextInput.getText().clear();
        this.edtSearchTextInput.requestFocus();
        Utilities.showKeyboard(this.getContext());
    }

    public void onSearchNext() {
        if (this.mIsSearching) {
            return;
        }
        if (this.mNoMoreFoundDialog != null && this.mNoMoreFoundDialog.isShowing()) {
            return;
        }
        SODoc var2 = this.getDoc();
        if (var2 != null) {
            this.mSearchDirection = 1;
            this.mIsSearching = true;
            this.startSearchTimeout();
            if (var2.p()) {
                var2.cancelSearch();
            }
            var2.d(false);
            this.searchText();
        }
    }

    public void onSearchPrevious() {
        if (this.mIsSearching) {
            return;
        }
        if (this.mNoMoreFoundDialog != null && this.mNoMoreFoundDialog.isShowing()) {
            return;
        }
        SODoc var2 = this.getDoc();
        if (var2 != null) {
            this.mSearchDirection = -1;
            this.mIsSearching = true;
            this.startSearchTimeout();
            if (var2.p()) {
                var2.cancelSearch();
            }
            var2.d(true);
            this.searchText();
        }
    }

    static boolean hasActiveDocView(DocView docView, boolean isFinished) {
        return !isFinished && docView != null && !docView.finished();
    }

    protected boolean isDocViewReady() {
        return hasActiveDocView(this.getDocView(), this.mFinished);
    }

    public void onSelectionChanged() {
        try {
            SODocSession var1 = this.mSession;
            if (var1 != null && var1.getDoc() != null && this.isDocViewReady()) {
                this.mDocView.onSelectionChanged();
                if (this.usePagesView() && this.isPageListVisible() && this.mDocListPageViews != null) {
                    this.mDocListPageViews.onSelectionChanged();
                }

                this.updateUIAppearance();
            }
        } catch (Exception exception) {
            exception.printStackTrace();
        }
    }

    public void onSelectionMonitor() {
        this.onSelectionChanged();
        DocView docView = this.getDocView();
        if (docView == null || docView.getSelectionLimits() == null) {
            this.defocusInputView();
        } else {
            this.focusInputView();
        }

    }

    @Override
    public void onShowKeyboard(final boolean var1) {
        if (this.isActivityActive() && !this.mFinished) {
            if (this.getPageCount() > 0) {
                this.keyboardShown = var1;
                this.onShowKeyboardPreventPush();
                if (!this.isFullScreen()) {
                    this.showUI(!var1);
                }

                if (this.usePagesView()) {
                    DocListPagesView var2 = this.getDocListPagesView();
                    if (var2 != null) {
                        var2.onShowKeyboard(var1);
                    }
                }

                final ViewTreeObserver var3 = this.getViewTreeObserver();
                if (var3 != null && var3.isAlive()) {
                    var3.addOnGlobalLayoutListener(new OnGlobalLayoutListener() {
                        public void onGlobalLayout() {
                            if (var3.isAlive()) {
                                var3.removeOnGlobalLayoutListener(this);
                            }
                            if (NUIDocView.this.mFinished) {
                                return;
                            }
                            DocView var1x = NUIDocView.this.getDocView();
                            if (var1x != null) {
                                var1x.onShowKeyboard(var1);
                            }

                            if (NUIDocView.this.mRunnable != null) {
                                NUIDocView.this.mRunnable.run();
                                NUIDocView.this.mRunnable = null;
                            }

                        }
                    });
                }
            }
        }
    }

    protected void onShowKeyboardPreventPush() {
        boolean var2;
        var2 = (this.activity().getWindow().getAttributes().flags & 1024) != 0;

        // if (var2) {
        // View var3 = ((BaseActivity) this.getContext()).findViewById(16908290);
        //
        // }
    }

    public void onTyping() {
        System.currentTimeMillis();
    }

    public void onUndoButton(View var1) {
        this.doUndo();
    }

    public void preSave() {
    }

    protected void preSaveQuestion(Runnable var1, Runnable var2) {
        if (var1 != null) {
            var1.run();
        }

    }

    @Override
    public void prefinish() {
        if (!this.mFinished) {
            this.mFinished = true;
            this.aa = false;
            SODocSession var1 = this.mSession;
            if (var1 != null && var1.getDoc() != null) {

                this.mSession.getDoc().a((p) null);
            }

            this.m = null;
            this.dismissProgressDialog();
            SOFileState var2 = this.mSOFileState;
            if (var2 != null) {
                var2.closeFile();
            }

            Utilities.hideKeyboard(this.getContext());
            DocView var3 = this.mDocView;
            if (var3 != null) {
                var3.finish();
                this.mDocView = null;
            }

            if (this.usePagesView()) {
                DocListPagesView var4 = this.mDocListPageViews;
                if (var4 != null) {
                    var4.finish();
                    this.mDocListPageViews = null;
                }
            }

            var1 = this.mSession;
            if (var1 != null) {
                var1.abort();
            }

            SODoc var5 = this.getDoc();
            if (var5 != null) {
                var5.M();
            }

            PageAdapter var6 = this.mAdapter;
            if (var6 != null) {
                var6.setDoc(null);
            }

            this.mAdapter = null;
            Boolean var7 = this.e;
            if (var7 != null) {
                this.endDocSession(var7);
                this.e = null;
            }

            if (this.mSession != null) {
                final AppLoadingDialog progressDialog1 = new AppLoadingDialog(this.getContext());
                progressDialog1.setMessage(this.getContext().getString(R.string.editor_wait));
                progressDialog1.setCancelable(false);
                if (progressDialog1.getWindow() != null) {
                    progressDialog1.getWindow().clearFlags(2);
                    progressDialog1.getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                }
                progressDialog1.setOnShowListener(new OnShowListener() {
                    public void onShow(DialogInterface var1) {
                        (new Handler()).postDelayed(new Runnable() {
                            public void run() {
                                if (NUIDocView.this.mSession != null) {
                                    NUIDocView.this.mSession.destroy();
                                }
                                progressDialog1.dismiss();
                                if (NUIDocView.this.mDoneListener != null) {
                                    NUIDocView.this.mDoneListener.done();
                                }

                            }
                        }, 800);
                    }
                });
                progressDialog1.show();
            } else {
                OnDoneListener var9 = this.mDoneListener;
                if (var9 != null) {
                    var9.done();
                }
            }

        }
    }

    protected void prepareToGoBack() {
    }

    public void releaseBitmaps() {
        this.setValid(false);
        this.q();
        this.s();
    }

    private void setValid(boolean var1) {
        DocView var2 = this.mDocView;
        if (var2 != null) {
            var2.setValid(var1);
        }

        if (this.usePagesView()) {
            DocListPagesView var3 = this.mDocListPageViews;
            if (var3 != null) {
                var3.setValid(var1);
            }
        }

    }

    public void reloadFile() {
    }

    protected void resetInputView() {
        InputView var1 = this.inputView;
        if (var1 != null) {
            var1.resetEditable();
        }

    }

    protected void scaleHeader() {
    }

    protected void scaleToolbar() {
    }

    @Override
    public void selectionupdated() {
        this.onSelectionChanged();
    }

    public void setConfigurableButtons() {
        if (this.btnSave != null) {
            if (this.mConfigOptions.p()) {
                this.btnSave.setVisibility(VISIBLE);
            } else {
                this.btnSave.setVisibility(GONE);
            }
        }
        if (this.shouldConfigureSaveAsPDFButton() && this.btnSaveAsPdf != null) {
            if (this.mConfigOptions.e()) {
                this.btnSaveAsPdf.setVisibility(VISIBLE);
            } else {
                this.btnSaveAsPdf.setVisibility(GONE);
            }
        }
        if (this.btnPrint != null) {
            // Show the print button so users can invoke the system print dialog.
            this.btnPrint.setVisibility(VISIBLE);
        }
        if (!this.mConfigOptions.c()) {
            if (this.btnUndo != null) {
                this.btnUndo.setVisibility(GONE);
            }

            if (this.btnRedo != null) {
                this.btnRedo.setVisibility(GONE);
            }
        }

        if (this.btnInsertImage != null) {
            if (this.mConfigOptions.k()) {
                this.btnInsertImage.setVisibility(VISIBLE);
            } else {
                this.btnInsertImage.setVisibility(GONE);
            }
        }
        if (this.btnInsertPhoto != null) {
            if (this.mConfigOptions.l()) {
                this.btnInsertPhoto.setVisibility(GONE);
            } else {
                this.btnInsertPhoto.setVisibility(GONE);
            }
        }

    }

    @Override
    public void setCurrentPage(int var1) {
        if (this.usePagesView()) {
            this.mDocListPageViews.setCurrentPage(var1);
            this.mDocListPageViews.scrollToPage(var1, false);
        }

        this.pageNumber = var1;
        this.setPageNumberText();
        this.mSession.getFileState().setPageNumber(this.pageNumber);
        this.updateFastScrollerPosition();
    }

    public void setIsComposing(boolean var1) {
        this.W = var1;
    }

    protected void setPageCount(int var1) {
        this.mPageCount = var1;
        this.mAdapter.setCount(var1);
        this.g();
        this.updateFastScrollerPosition();
    }

    protected void setPageNumberText() {
        (new Handler()).post(new Runnable() {
            public void run() {
                if (NUIDocView.this.tvPageNumber != null) {
                    NUIDocView.this.tvPageNumber.setVisibility(VISIBLE);
                    NUIDocView.this.tvPageNumber.setText(NUIDocView.this.getPageNumberText());
                    NUIDocView.this.tvPageNumber.measure(0, 0);
                }
            }
        });
    }

    public void setSearchStart() {
        SODoc doc = getDoc();
        if (doc != null && this.mDocView != null) {
            android.util.Log.d("SEARCH_DEBUG", "setSearchStart() resetting to page: 0");
            doc.a(0, 0.0F, 0.0F);
        }
    }

    protected void setStartPage(int var1) {
        this.RS = var1;
    }

    protected boolean shouldConfigureSaveAsPDFButton() {
        return true;
    }

    protected void onHideKeyBoard(Runnable runnable) {
        boolean isKeyBoardShow;
        isKeyBoardShow = this.getKeyboardHeight() > 0;
        label29: {
            Utilities.hideKeyboard(this.getContext());
            if (!isKeyBoardShow) {
                break label29;
            }
            this.mRunnable = runnable;
            return;
        }

        runnable.run();
    }

    @Override
    public boolean showKeyboard() {
        Utilities.showKeyboard(this.getContext());
        return true;
    }

    public void showUI(boolean var1) {
        if (isEditingActive()) {
            if (this.toolbarEditContainer != null) this.toolbarEditContainer.setVisibility(VISIBLE);
            if (this.bottomToolBarEdit != null) this.bottomToolBarEdit.setVisibility(VISIBLE);
            if (this.headerContainer != null) this.headerContainer.setVisibility(VISIBLE);
            if (this.bottomContainer != null) this.bottomContainer.setVisibility(VISIBLE);
            return;
        }

        label46: {
            // label45:
            {
                View mHeaderView = this.findViewById(R.id.header);
                if (this.isLandscapePhone()) {
                    // if (!this.isSearchVisible()) {
                    // mHeaderView.setVisibility(GONE);
                    // break label45;
                    // }
                } else if (mHeaderView.getVisibility() == VISIBLE) {
                    break label46;
                }
                mHeaderView.setVisibility(VISIBLE);
            }
            this.layoutNow();
        }
        if (this.mConfigOptions.A() && var1) {
            this.aw = false;
            if (this.getDocView() != null) {
                this.getDocView().onFullscreen(false);
            }
            this.layoutNow();
        }

    }

    public void start(Uri var1, boolean var2, int var3, String var4, OnDoneListener listener) {
        this.T = var2;
        this.mStartUri = var1;
        this.k = var4;
        this.mDoneListener = listener;
        this.c();
        this.e();
        this.d();
    }

    public void start(SODocSession var1, int var2, String var3, OnDoneListener var4) {
        this.mIsSession = true;
        this.mSession = var1;
        this.T = false;
        this.setStartPage(var2);
        this.mDoneListener = var4;
        this.U = var3;
        this.c();
        this.e();
        this.d();
    }

    public void start(SOFileState var1, int var2, OnDoneListener listener) {
        this.mIsSession = false;
        this.T = var1.isTemplate();
        this.mState = var1;
        this.setStartPage(var2);
        this.mDoneListener = listener;
        this.c();
        this.e();
        this.d();
    }

    public void triggerOrientationChange() {
        this.ao = true;
    }

    public void triggerRender() {
        try {
            DocView var1 = this.mDocView;
            if (var1 != null) {
                var1.triggerRender();
            }

            if (this.mDocListPageViews != null && this.usePagesView() && this.isPageListVisible()) {
                this.mDocListPageViews.triggerRender();
            }
        } catch (NullPointerException e) {
            e.printStackTrace();
        }
    }

    protected void updateEditUIAppearance() {
        DocView docView = this.getDocView();
        SODoc var9 = this.getDoc();
        if (this.mFinished || docView == null || var9 == null) {
            return;
        }
        SOSelectionLimits var1 = docView.getSelectionLimits();
        boolean var2 = true;
        boolean var3;
        boolean var5;
        boolean var6;
        if (var1 != null) {
            var3 = var1.getIsActive();
            boolean var4;
            var4 = var3 && !var1.getIsCaret();

            var5 = var3;
            var6 = var4;
            if (var3) {
                var1.getIsCaret();
                var5 = true;
                var6 = var4;
            }
        } else {
            var5 = false;
            var6 = false;
        }

        var3 = var6 && !var9.selectionIsAutoshapeOrImage();

        this.btnTextBold.setEnable(var3);
        EditBtn var7 = this.btnTextBold;
        boolean var8;
        var8 = var3 && var9.getSelectionIsBold();

        var7.setSelected(var8);
        this.btnTextItalic.setEnable(var3);
        var7 = this.btnTextItalic;
        var8 = var3 && var9.getSelectionIsItalic();

        var7.setSelected(var8);
        this.btnTextUnder.setEnable(var3);
        var7 = this.btnTextUnder;
        var8 = var3 && var9.getSelectionIsUnderlined();

        var7.setSelected(var8);
        this.btnTextStrikeTrough.setEnable(var3);
        var7 = this.btnTextStrikeTrough;
        var3 = var3 && var9.getSelectionIsLinethrough();

        var7.setSelected(var3);
        this.btnAlignLeft.setEnable(var5);
        var7 = this.btnAlignLeft;
        var3 = var5 && var9.getSelectionIsAlignLeft();

        var7.setSelected(var3);
        this.btnAlignCenter.setEnable(var5);
        var7 = this.btnAlignCenter;
        var3 = var5 && var9.getSelectionIsAlignCenter();

        var7.setSelected(var3);
        this.btnAlignRight.setEnable(var5);
        var7 = this.btnAlignRight;
        var3 = var5 && var9.getSelectionIsAlignRight();

        var7.setSelected(var3);
        this.btnAlignJustify.setEnable(var5);
        var7 = this.btnAlignJustify;
        var3 = var5 && var9.getSelectionIsAlignJustify();

        var7.setSelected(var3);
        this.btnListBullets.setEnable(var5);
        var7 = this.btnListBullets;
        var3 = var5 && var9.getSelectionListStyleIsDisc();

        var7.setSelected(var3);
        this.btnListNumbers.setEnable(var5);
        var7 = this.btnListNumbers;
        var3 = var5 && var9.getSelectionListStyleIsDecimal();

        var7.setSelected(var3);
        EditBtn var10 = this.btnIndentIncrease;
        var3 = var5 && this.o();

        var10.setEnable(var3);
        var10 = this.btnIndentDecrease;
        if (var5 && this.p()) {
            var5 = var2;
        } else {
            var5 = false;
        }

        var10.setEnable(var5);
    }

    protected void updateInsertUIAppearance() {
        DocView docView = this.getDocView();
        if (this.mFinished || docView == null) {
            return;
        }
        SOSelectionLimits var1 = docView.getSelectionLimits();
        boolean var2;
        var2 = var1 != null && var1.getIsActive() && var1.getIsCaret();

        if (this.btnInsertImage != null && this.mConfigOptions.k()) {
            this.btnInsertImage.setEnable(var2);
        }

        if (this.btnInsertPhoto != null && this.mConfigOptions.l()) {
            this.btnInsertPhoto.setEnable(var2);
        }

    }

    protected void updateReviewUIAppearance() {
    }

    protected void updateSaveUIAppearance() {
        if (this.btnSave != null) {
            boolean var1 = this.documentHasBeenModified();
            boolean var2 = this.mConfigOptions.c();
            boolean var3 = false;
            if (!var2) {
                var1 = false;
            }
            if (this.T) {
                var1 = var3;
            }
        }

    }

    protected void updateUIAppearance() {
        this.updateSaveUIAppearance();
        DocView docView = this.getDocView();
        if (!this.isDocViewReady()) {
            return;
        }
        SOSelectionLimits var1 = docView.getSelectionLimits();
        boolean var2 = true;
        boolean var3;
        boolean var4;
        boolean var5;
        if (var1 != null) {
            var3 = var1.getIsActive();
            var4 = var3 && !var1.getIsCaret();

            var5 = var3 && var1.getIsCaret();
        } else {
            var5 = false;
            var4 = false;
        }
        SODoc doc = this.getDoc();
        if (this.mConfigOptions.c() && doc != null) {
            this.updateEditUIAppearance();
            this.updateUndoUIAppearance();
            boolean var6 = doc.selectionIsAutoshapeOrImage();
            var3 = var4 && !var6;
            long var7 = Math.round(doc.getSelectionFontSize());
            EditBtn var12;
            if (var3) {
                var12 = this.btnFontUp;
                boolean var10;
                var10 = var7 < 72L;

                var12.setEnable(var10);
                var12 = this.btnFontDown;
                var10 = var7 > 6L;

                var12.setEnable(var10);
            } else {
                this.btnFontUp.setEnable(false);
                this.btnFontDown.setEnable(false);
            }
            this.btnTextColor.setEnable(var3);
            this.btnTextBg.setEnable(var3);
            var3 = var4 && doc.getSelectionCanBeDeleted();
            this.btnCut.setEnable(var3);
            var3 = var4 && doc.getSelectionCanBeCopied();
            this.btnCopy.setEnable(var3);
            if (!var6 && (var5 || var4) && doc.J()) {
                var3 = var2;
            } else {
                var3 = false;
            }

            this.btnPaste.setEnable(var3);
            this.updateInsertUIAppearance();
        }
    }

    protected void updateUndoUIAppearance() {
        SODocSession var1 = this.mSession;
        if (var1 != null && var1.getDoc() != null) {
            int var2 = this.mSession.getDoc().getCurrentEdit();
            int var3 = this.mSession.getDoc().getNumEdits();
            boolean var4 = false;
            boolean var5;
            var5 = var2 > 0;

            this.setEnableButton(this.btnUndo, var5);
            var5 = var4;
            if (var2 < var3) {
                var5 = true;
            }

            this.setEnableButton(this.btnRedo, var5);
        }

    }

    protected boolean usePagesView() {
        return true;
    }

    public boolean wasTyping() {
        boolean var1;
        long ar = 0L;
        var1 = System.currentTimeMillis() - ar < 500L;

        return var1;
    }

    protected class TabData {
        public int contentId;
        public int layoutId;
        public String name;
        public int visibility;

        public TabData(String var2, int var3, int var4, int var5) {
            this.name = var2;
            this.contentId = var3;
            this.layoutId = var4;
            this.visibility = var5;
        }
    }
}
