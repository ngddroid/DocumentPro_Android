
package com.arkay.gkinhindi.photopick.internal.ui;

import android.database.Cursor;
import android.os.Bundle;

import androidx.annotation.Nullable;

import com.arkay.gkinhindi.photopick.internal.entity.Album;
import com.arkay.gkinhindi.photopick.internal.entity.Item;
import com.arkay.gkinhindi.photopick.internal.entity.SelectionSpec;
import com.arkay.gkinhindi.photopick.internal.model.AlbumMediaCollection;
import com.arkay.gkinhindi.photopick.internal.ui.adapter.PreviewPagerAdapter;

import java.util.ArrayList;
import java.util.List;

public class AlbumPreviewActivity extends BasePreviewActivity implements
        AlbumMediaCollection.AlbumMediaCallbacks {

    public static final String EXTRA_ALBUM = "extra_album";
    public static final String EXTRA_ITEM = "extra_item";

    private final AlbumMediaCollection mCollection = new AlbumMediaCollection();

    private boolean mIsAlreadySetPosition;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!SelectionSpec.getInstance().hasInited) {
            setResult(RESULT_CANCELED);
            finish();
            return;
        }
        mCollection.onCreate(this, this);
        Album album = getIntent().getParcelableExtra(EXTRA_ALBUM);
        mCollection.load(album);

        Item item = getIntent().getParcelableExtra(EXTRA_ITEM);
        if (mSpec.countable) {
            int checkedNum = mSelectedCollection.checkedNumOf(item);
            mCheckView.setCheckedNum(checkedNum);
            mCheckView.setEnabled(checkedNum > 0 || !mSelectedCollection.maxSelectableReached());
        } else {
            boolean checked = mSelectedCollection.isSelected(item);
            mCheckView.setChecked(checked);
            mCheckView.setEnabled(checked || !mSelectedCollection.maxSelectableReached());
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        mCollection.onDestroy();
    }

    @Override
    public void onAlbumMediaLoad(Cursor cursor) {
        if (cursor == null || mIsAlreadySetPosition) {
            return;
        }
        List<Item> items = new ArrayList<>();
        while (cursor.moveToNext()) {
            Item item = Item.valueOf(cursor);
            if (!item.isCapture()) {
                items.add(item);
            }
        }
//        cursor.close();

        if (items.isEmpty()) {
            return;
        }

        PreviewPagerAdapter adapter = (PreviewPagerAdapter) mPager.getAdapter();
        adapter.addAll(items);
        adapter.notifyDataSetChanged();
        mIsAlreadySetPosition = true;
        Item selected = getIntent().getParcelableExtra(EXTRA_ITEM);
        int selectedIndex = items.indexOf(selected);
        if (selectedIndex < 0) {
            selectedIndex = 0;
        }
        mPager.setCurrentItem(selectedIndex, false);
        mPreviousPos = selectedIndex;
        tvNumberPhoto.setText((selectedIndex + 1) + "/" + adapter.getCount());
    }

    @Override
    public void onAlbumMediaReset() {

    }
}
