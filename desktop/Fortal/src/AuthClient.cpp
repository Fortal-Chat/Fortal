#include "AuthClient.h"

AuthClient::AuthClient(QObject* parent) : QObject(parent), m_tManager(std::make_unique<TokenManager>()) {
    connect(m_tManager.get(), &TokenManager::loaded, this, &AuthClient::onTokenLoaded);
}

void AuthClient::login(const QString& login, const QString& password) {
    if (busy() || !m_api) return;
    m_reply = m_api->post("/auth/login", AuthProtocol::loginBody(login, password));
    connect(m_reply, &ApiReply::succeeded, this, &AuthClient::onSessionReceived);
    connect(m_reply, &ApiReply::failed, this, &AuthClient::onRequestFailed);
    emit busyChanged();
}

void AuthClient::registerUser(const QString& username, const QString& email, const QString& password) {
    if (busy() || !m_api) return;
    m_reply = m_api->post("/auth/register", AuthProtocol::registerBody(username, email, password));
    connect(m_reply, &ApiReply::succeeded, this, &AuthClient::onSessionReceived);
    connect(m_reply, &ApiReply::failed, this, &AuthClient::onRequestFailed);
    emit busyChanged();
}

void AuthClient::logout() {
    m_session = AuthProtocol::Session{};
    if (m_api) m_api->setToken({});
    m_tManager->clear();
    emit sessionChanged();
}

void AuthClient::restoreSession() {
    if (busy() || !m_api) return;
    m_tManager->load();
}

ApiClient* AuthClient::api() const {
    return m_api;
}

void AuthClient::setApi(ApiClient* api) {
    if (api == m_api) return;
    if (m_api) m_api->disconnect(this);
    m_api = api;
    if (m_api) connect(m_api, &ApiClient::unauthorized, this, &AuthClient::onUnauthorized);
    emit apiChanged();
}

bool AuthClient::busy() const {
    return m_reply != nullptr;
}

QString AuthClient::token() const {
    return m_session.token;
}

QString AuthClient::username() const {
    return m_session.user.username;
}

void AuthClient::onSessionReceived(const QByteArray& body) {
    m_reply = nullptr;
    emit busyChanged();

    const auto session = AuthProtocol::parseSession(body);
    if(!session) {
        emit authFailed("bad_response", "Некорректный ответ сервера");
        return;
    }
    m_session = *session;
    if (m_api) m_api->setToken(m_session.token);
    m_tManager->save(m_session.token);
    emit sessionChanged();
    emit loggedIn();
}

void AuthClient::onRequestFailed(const QString& code, const QString& message) {
    m_reply = nullptr;
    emit busyChanged();
    emit authFailed(code, message);
}

void AuthClient::onUnauthorized() {
    logout();
    emit sessionExpired();
}

void AuthClient::onTokenLoaded(const QString& token) {
    if (!m_api) return;
    if (token.isEmpty()) {
        emit sessionMissing();
        return;
    }

    m_api->setToken(token);
    m_reply = m_api->get("/users/me");
    connect(m_reply, &ApiReply::succeeded, this, &AuthClient::onUserReceived);
    connect(m_reply, &ApiReply::failed, this, &AuthClient::onRestoreFailed);
    emit busyChanged();
}

void AuthClient::onUserReceived(const QByteArray& body) {
    m_reply = nullptr;
    emit busyChanged();

    const auto user = AuthProtocol::parseUser(body);
    if(!user) {
        emit authFailed("bad_response", "Некорректный ответ сервера");
        return;
    }

    if (m_api) m_session.token = m_api->token();
    m_session.user = user.value();

    emit sessionChanged();
    emit loggedIn();
}

void AuthClient::onRestoreFailed(const QString& code, const QString& message) {
    m_reply = nullptr;
    emit busyChanged();
    if (code == "unauthorized") return;
    emit restoreFailed(code, message);
}