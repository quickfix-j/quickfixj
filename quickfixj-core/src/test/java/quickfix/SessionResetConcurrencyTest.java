package quickfix;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import quickfix.field.ClOrdID;
import quickfix.field.MsgType;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CyclicBarrier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.Assert.assertTrue;

/**
 * Session reset racing with application threads calling Session.send must leave
 * every stored message under the sequence number it was sent with (GH-1402).
 */
public class SessionResetConcurrencyTest {

    private static final int ROUNDS = 300;
    private static final int SENDERS = 7;
    private static final int MESSAGES_PER_SENDER = 20;
    private static final Pattern MSG_SEQ_NUM = Pattern.compile("\u000134=(\\d+)\u0001");

    @Rule
    public TemporaryFolder temporaryFolder = new TemporaryFolder();

    @Test
    public void testSendWhileResetKeepsStoreConsistent() throws Exception {
        final SessionID sessionID = new SessionID(FixVersions.BEGINSTRING_FIX44, "SENDER", "TARGET");
        final SessionSettings settings = new SessionSettings();
        settings.setString(sessionID, FileStoreFactory.SETTING_FILE_STORE_PATH,
                temporaryFolder.getRoot().getAbsolutePath());

        final List<String> problems = new ArrayList<>();
        try (Session session = new SessionFactoryTestSupport.Builder()
                .setSessionId(sessionID)
                .setApplication(new ApplicationAdapter())
                .setIsInitiator(true)
                .setMessageStoreFactory(new FileStoreFactory(settings))
                .setPersistMessages(true)
                .build()) {
            for (int round = 0; round < ROUNDS; round++) {
                runRound(session);
                final String problem = checkStore(session);
                if (problem != null) {
                    problems.add("round " + round + ": " + problem);
                }
                session.reset();
            }
        }
        assertTrue("Message store damaged in " + problems.size() + " of " + ROUNDS + " rounds: "
                + (problems.isEmpty() ? "" : problems.get(0)), problems.isEmpty());
    }

    private void runRound(final Session session) throws Exception {
        final CyclicBarrier barrier = new CyclicBarrier(SENDERS + 1);
        final List<Thread> threads = new ArrayList<>();
        final Thread resetter = new Thread(() -> {
            await(barrier);
            Thread.yield();
            session.reset();
        });
        threads.add(resetter);
        for (int s = 0; s < SENDERS; s++) {
            final int sender = s;
            threads.add(new Thread(() -> {
                await(barrier);
                for (int n = 0; n < MESSAGES_PER_SENDER; n++) {
                    final Message order = new Message();
                    order.getHeader().setString(MsgType.FIELD, "D");
                    order.setString(ClOrdID.FIELD, "o" + sender + "-" + n);
                    session.send(order);
                }
            }));
        }
        for (final Thread t : threads) {
            t.start();
        }
        for (final Thread t : threads) {
            t.join();
        }
    }

    private static void await(final CyclicBarrier barrier) {
        try {
            barrier.await();
        } catch (final Exception e) {
            throw new RuntimeException(e);
        }
    }

    private String checkStore(final Session session) throws Exception {
        final MessageStore store = session.getStore();
        final int next = store.getNextSenderMsgSeqNum();
        for (int seq = 1; seq < next; seq++) {
            final List<String> stored = new ArrayList<>();
            try {
                store.get(seq, seq, stored);
            } catch (final IOException e) {
                return "sequence number " + seq + " unreadable: " + e;
            }
            if (stored.size() != 1) {
                return "sequence number " + seq + " holds " + stored.size() + " messages";
            }
            final Matcher m = MSG_SEQ_NUM.matcher(stored.get(0));
            if (!m.find() || Integer.parseInt(m.group(1)) != seq) {
                return "sequence number " + seq + " holds " + stored.get(0).replace('\u0001', '|');
            }
        }
        return null;
    }
}
