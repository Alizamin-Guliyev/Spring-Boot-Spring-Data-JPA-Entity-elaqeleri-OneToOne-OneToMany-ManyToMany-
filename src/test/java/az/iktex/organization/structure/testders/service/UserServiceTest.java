package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.Passport;
import az.iktex.organization.structure.testders.entity.User;
import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.enums.Gender;
import az.iktex.organization.structure.testders.exception.AlreadyExistsException;
import az.iktex.organization.structure.testders.exception.NotFoundException;
import az.iktex.organization.structure.testders.mapper.PassportMapper;
import az.iktex.organization.structure.testders.mapper.UserMapper;
import az.iktex.organization.structure.testders.repository.PassportRepository;
import az.iktex.organization.structure.testders.repository.UserRepository;
import az.iktex.organization.structure.testders.request.PassportRequest;
import az.iktex.organization.structure.testders.request.UserRequest;
import az.iktex.organization.structure.testders.response.PassportResponse;
import az.iktex.organization.structure.testders.response.UserResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private PassportRepository passportRepository;
    @Mock
    private UserMapper userMapper;
    @Mock
    private PassportMapper passportMapper;

    @InjectMocks
    private UserService userService;

    private final UserRequest request = new UserRequest("Ali", "Quliyev", "ali@mail.az", Gender.MALE);
    private final PassportRequest passportRequest = new PassportRequest("AA1234567", LocalDate.of(2020, 1, 1), "AZ");
    private final UserResponse response = mock(UserResponse.class);
    private final PassportResponse passportResponse = mock(PassportResponse.class);

    private static User userWithPassport(Passport passport) {
        User user = new User();
        user.setId(1L);
        user.setPassport(passport);
        return user;
    }

    @Test
    void create_savesUser() {
        User user = new User();
        when(userRepository.existsByEmail("ali@mail.az")).thenReturn(false);
        when(userMapper.toEntity(request)).thenReturn(user);
        when(userRepository.save(user)).thenReturn(user);
        when(userMapper.toResponse(user)).thenReturn(response);

        assertThat(userService.create(request)).isSameAs(response);
    }

    @Test
    void create_throwsWhenEmailExists() {
        when(userRepository.existsByEmail("ali@mail.az")).thenReturn(true);

        assertThatThrownBy(() -> userService.create(request))
                .isInstanceOf(AlreadyExistsException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.USER_EMAIL_EXISTS);
        verify(userRepository, never()).save(any());
    }

    @Test
    void getById_returnsUser() {
        User user = new User();
        when(userRepository.findByIdWithPassport(1L)).thenReturn(Optional.of(user));
        when(userMapper.toResponse(user)).thenReturn(response);

        assertThat(userService.getById(1L)).isSameAs(response);
    }

    @Test
    void getById_throwsWhenNotFound() {
        when(userRepository.findByIdWithPassport(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.getById(1L))
                .isInstanceOf(NotFoundException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.USER_NOT_FOUND);
    }

    @Test
    void getByEmail_returnsUser() {
        User user = new User();
        when(userRepository.findByEmailWithPassport("ali@mail.az")).thenReturn(Optional.of(user));
        when(userMapper.toResponse(user)).thenReturn(response);

        assertThat(userService.getByEmail("ali@mail.az")).isSameAs(response);
    }

    @Test
    void getByEmail_throwsWhenNotFound() {
        when(userRepository.findByEmailWithPassport("ali@mail.az")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.getByEmail("ali@mail.az"))
                .isInstanceOf(NotFoundException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.USER_NOT_FOUND);
    }

    @Test
    void getAll_withoutGender_returnsAll() {
        List<User> users = List.of(new User());
        List<UserResponse> responses = List.of(response);
        when(userRepository.findAllWithPassport()).thenReturn(users);
        when(userMapper.toResponseList(users)).thenReturn(responses);

        assertThat(userService.getAll(null)).isSameAs(responses);
        verify(userRepository, never()).findAllByGenderWithPassport(any());
    }

    @Test
    void getAll_withGender_filtersByGender() {
        List<User> users = List.of(new User());
        List<UserResponse> responses = List.of(response);
        when(userRepository.findAllByGenderWithPassport(Gender.FEMALE)).thenReturn(users);
        when(userMapper.toResponseList(users)).thenReturn(responses);

        assertThat(userService.getAll(Gender.FEMALE)).isSameAs(responses);
        verify(userRepository, never()).findAllWithPassport();
    }

    @Test
    void getWithoutPassport_returnsUsers() {
        List<User> users = List.of(new User());
        List<UserResponse> responses = List.of(response);
        when(userRepository.findByPassportIsNull()).thenReturn(users);
        when(userMapper.toResponseList(users)).thenReturn(responses);

        assertThat(userService.getWithoutPassport()).isSameAs(responses);
    }

    @Test
    void update_updatesUser() {
        User user = new User();
        when(userRepository.findByIdWithPassport(1L)).thenReturn(Optional.of(user));
        when(userRepository.existsByEmailAndIdNot("ali@mail.az", 1L)).thenReturn(false);
        when(userMapper.toResponse(user)).thenReturn(response);

        assertThat(userService.update(1L, request)).isSameAs(response);
        verify(userMapper).updateEntity(request, user);
    }

    @Test
    void update_throwsWhenEmailUsedByAnotherUser() {
        when(userRepository.findByIdWithPassport(1L)).thenReturn(Optional.of(new User()));
        when(userRepository.existsByEmailAndIdNot("ali@mail.az", 1L)).thenReturn(true);

        assertThatThrownBy(() -> userService.update(1L, request))
                .isInstanceOf(AlreadyExistsException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.USER_EMAIL_USED);
        verify(userMapper, never()).updateEntity(any(), any());
    }

    @Test
    void delete_deletesUser() {
        User user = new User();
        when(userRepository.findByIdWithPassport(1L)).thenReturn(Optional.of(user));

        userService.delete(1L);

        verify(userRepository).delete(user);
    }

    @Test
    void addPassport_savesPassportForUser() {
        User user = userWithPassport(null);
        Passport passport = new Passport();
        when(userRepository.findByIdWithPassport(1L)).thenReturn(Optional.of(user));
        when(passportRepository.existsBySerialNumber("AA1234567")).thenReturn(false);
        when(passportMapper.toEntity(passportRequest)).thenReturn(passport);
        when(passportRepository.save(passport)).thenReturn(passport);
        when(passportMapper.toResponse(passport)).thenReturn(passportResponse);

        assertThat(userService.addPassport(1L, passportRequest)).isSameAs(passportResponse);
        assertThat(user.getPassport()).isSameAs(passport);
        assertThat(passport.getUser()).isSameAs(user);
    }

    @Test
    void addPassport_throwsWhenUserAlreadyHasPassport() {
        when(userRepository.findByIdWithPassport(1L)).thenReturn(Optional.of(userWithPassport(new Passport())));

        assertThatThrownBy(() -> userService.addPassport(1L, passportRequest))
                .isInstanceOf(AlreadyExistsException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.USER_PASSPORT_EXISTS);
        verify(passportRepository, never()).save(any());
    }

    @Test
    void addPassport_throwsWhenSerialNumberExists() {
        when(userRepository.findByIdWithPassport(1L)).thenReturn(Optional.of(userWithPassport(null)));
        when(passportRepository.existsBySerialNumber("AA1234567")).thenReturn(true);

        assertThatThrownBy(() -> userService.addPassport(1L, passportRequest))
                .isInstanceOf(AlreadyExistsException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.PASSPORT_SERIAL_EXISTS);
        verify(passportRepository, never()).save(any());
    }

    @Test
    void getPassport_returnsPassport() {
        Passport passport = new Passport();
        when(userRepository.findByIdWithPassport(1L)).thenReturn(Optional.of(userWithPassport(passport)));
        when(passportMapper.toResponse(passport)).thenReturn(passportResponse);

        assertThat(userService.getPassport(1L)).isSameAs(passportResponse);
    }

    @Test
    void getPassport_throwsWhenUserHasNoPassport() {
        when(userRepository.findByIdWithPassport(1L)).thenReturn(Optional.of(userWithPassport(null)));

        assertThatThrownBy(() -> userService.getPassport(1L))
                .isInstanceOf(NotFoundException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.PASSPORT_NOT_FOUND);
    }

    @Test
    void deletePassport_removesPassportFromUser() {
        User user = userWithPassport(new Passport());
        when(userRepository.findByIdWithPassport(1L)).thenReturn(Optional.of(user));

        userService.deletePassport(1L);

        assertThat(user.getPassport()).isNull();
    }

    @Test
    void deletePassport_throwsWhenUserHasNoPassport() {
        when(userRepository.findByIdWithPassport(1L)).thenReturn(Optional.of(userWithPassport(null)));

        assertThatThrownBy(() -> userService.deletePassport(1L))
                .isInstanceOf(NotFoundException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.PASSPORT_NOT_FOUND);
    }
}
