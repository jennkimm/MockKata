import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookingSchedulerTest {
    @Mock
    SmsSender smsSender;

    @Mock
    MailSender mailSender;

    @InjectMocks
    BookingScheduler scheduler = new BookingScheduler(10);;

    @Test
    public void 예약은_정시에만_가능하다_정시가_아닌경우_예약불가() {
        Customer customer = new Customer("Kim", "010-1111-2222");
        Schedule schedule = new Schedule(LocalDateTime.of(2026,5,29,18,30), 2, customer);

        assertThatThrownBy(() -> scheduler.addSchedule(schedule))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Booking should be on the hour.");

    }

    @Test
    public void 예약은_정시에만_가능하다_정시인_경우_예약가능() {
        Customer customer = new Customer("Kim", "010-1111-2222");
        Schedule schedule = new Schedule(LocalDateTime.of(2026,5,29,19,00), 2, customer);

        scheduler.addSchedule(schedule);

        assertThat(scheduler.hasSchedule(schedule)).isTrue();
    }

    @Test
    public void 시간대별_인원제한이_있다_같은_시간대에_Capacity_초과할_경우_예외발생() {
        BookingScheduler bookingScheduler = new BookingScheduler(5);
        Customer customer = new Customer("Kim", "010-1111-2222");

        Schedule schedule1 = new Schedule(
                LocalDateTime.of(2026, 5, 29, 18, 0),
                3,
                customer
        );

        Schedule schedule2 = new Schedule(
                LocalDateTime.of(2026, 5, 29, 18, 0),
                3,
                customer
        );

        bookingScheduler.addSchedule(schedule1);
        assertThatThrownBy(() -> bookingScheduler.addSchedule(schedule2))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Number of people is over restaurant capacity per hour");

    }

    @Test
    public void 시간대별_인원제한이_있다_같은_시간대가_다르면_Capacity_차있어도_스케쥴_추가_성공() {

        BookingScheduler bookingScheduler = new BookingScheduler(5);
        Customer customer = new Customer("Kim", "010-1111-2222");

        Schedule schedule1 = new Schedule(
                LocalDateTime.of(2026, 5, 29, 18, 0),
                3,
                customer
        );

        Schedule schedule2 = new Schedule(
                LocalDateTime.of(2026, 5, 29, 19, 0),
                3,
                customer
        );

        bookingScheduler.addSchedule(schedule1);
        bookingScheduler.addSchedule(schedule2);

        assertThat(bookingScheduler.hasSchedule(schedule1)).isTrue();
        assertThat(bookingScheduler.hasSchedule(schedule2)).isTrue();
    }

    @Test
    public void 예약완료시_SMS는_무조건_발송() {
        scheduler = new BookingScheduler(10);
        scheduler.setSmsSender(smsSender);

        Customer customer = new Customer("Kim", "010-1111-2222");
        Schedule schedule = new Schedule(LocalDateTime.of(2026,5,29,19,00), 2, customer);

        scheduler.addSchedule(schedule);

        verify(smsSender).send(schedule);
    }

    @Test
    public void 이메일이_없는_경우에는_이메일_미발송() {
        scheduler = new BookingScheduler(10);
        scheduler.setMailSender(mailSender);

        Customer customer = new Customer("Kim", "010-1111-2222");
        Schedule schedule = new Schedule(LocalDateTime.of(2026,5,29,19,00), 2, customer);

        scheduler.addSchedule(schedule);

        verify(mailSender, never()).sendMail(any());
    }

    @Test
    public void 이메일이_있는_경우에는_이메일_발송() {
        scheduler = new BookingScheduler(10);
        scheduler.setMailSender(mailSender);

        Customer customer = new Customer("Kim", "010-1111-2222", "kim@test.com");
        Schedule schedule = new Schedule(LocalDateTime.of(2026,5,29,19,00), 2, customer);

        scheduler.addSchedule(schedule);

        verify(mailSender).sendMail(schedule);
    }

    BookingScheduler bookingScheduler = spy(new BookingScheduler(10));;

    @Test
    public void 현재날짜가_일요일인_경우_예약불가_예외처리() {

        LocalDateTime sunday =
                LocalDateTime.of(2026, 5, 31, 12, 0);
        when(bookingScheduler.getNow()).thenReturn(sunday);

        try {
            Customer customer = new Customer("Kim", "010-1111-2222", "kim@test.com");
            Schedule newSchedule = new Schedule(bookingScheduler.getNow(), 2, customer);

        }
        catch (RuntimeException e) {
            assertThat(e.getMessage()).isEqualTo("Booking system is not available on sunday");
        }
    }

    @Test
    public void 현재날짜가_일요일이_아닌경우_예약가능() {
        LocalDateTime friday =
                LocalDateTime.of(2026, 5, 29, 12, 0);
        when(bookingScheduler.getNow()).thenReturn(friday);

        Customer customer = new Customer("Kim", "010-1111-2222", "kim@test.com");
        Schedule newSchedule = new Schedule(bookingScheduler.getNow(), 2, customer);

        bookingScheduler.addSchedule(newSchedule);
        assertThat(bookingScheduler.hasSchedule(newSchedule)).isTrue();
    }
}