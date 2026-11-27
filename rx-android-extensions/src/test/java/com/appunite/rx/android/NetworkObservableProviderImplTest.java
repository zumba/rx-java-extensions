package com.appunite.rx.android;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.IntentFilter;
import android.net.ConnectivityManager;

import com.appunite.rx.observables.NetworkObservableProvider.NetworkStatus;

import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import rx.Subscription;
import rx.observers.TestSubscriber;

import static com.google.common.truth.Truth.assertThat;
import static org.mockito.Matchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class NetworkObservableProviderImplTest {

    private Context context;
    private NetworkObservableProviderImpl provider;

    @Before
    public void setUp() {
        context = mock(Context.class);
        when(context.getSystemService(Context.CONNECTIVITY_SERVICE)).thenReturn(mock(ConnectivityManager.class));
        provider = new NetworkObservableProviderImpl(context);
    }

    @Test
    public void unsubscribingLastSubscriber_unregistersReceiver() {
        final Subscription subscription = provider.networkObservable().subscribe(new TestSubscriber<NetworkStatus>());

        final ArgumentCaptor<BroadcastReceiver> receiver = ArgumentCaptor.forClass(BroadcastReceiver.class);
        verify(context).registerReceiver(receiver.capture(), any(IntentFilter.class));
        verify(context, never()).unregisterReceiver(any(BroadcastReceiver.class));

        subscription.unsubscribe();

        verify(context).unregisterReceiver(receiver.getValue());
    }

    @Test
    public void takeOne_unregistersReceiver() {
        final TestSubscriber<NetworkStatus> subscriber = new TestSubscriber<>();

        provider.networkObservable().take(1).subscribe(subscriber);

        assertThat(subscriber.getOnNextEvents()).containsExactly(NetworkStatus.NO_NETWORK);
        verify(context).unregisterReceiver(any(BroadcastReceiver.class));
    }

    @Test
    public void repeatedReconnects_doNotLeakReceivers() {
        for (int i = 0; i < 5; i++) {
            provider.networkObservable().subscribe(new TestSubscriber<NetworkStatus>()).unsubscribe();
        }

        verify(context, times(5)).registerReceiver(any(BroadcastReceiver.class), any(IntentFilter.class));
        verify(context, times(5)).unregisterReceiver(any(BroadcastReceiver.class));
    }
}
