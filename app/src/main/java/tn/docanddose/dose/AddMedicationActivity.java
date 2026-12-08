package tn.docanddose.dose;

import android.app.Activity;
import android.os.Bundle;
import tn.docanddose.R;

public final class AddMedicationActivity extends Activity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.dose_form);
    }
}
