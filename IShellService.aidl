package app.stretchglass;

interface IShellService {
    // обязательный код транзакции для Shizuku UserService
    void destroy() = 16777114;

    String exec(String command) = 1;

    // следит за фокусом и сбрасывает экран, когда игра закрыта
    void watch(String pkg) = 2;
}
