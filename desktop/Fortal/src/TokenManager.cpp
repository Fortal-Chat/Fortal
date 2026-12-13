#include "TokenManager.h"

#include <QDebug>
#include <qtkeychain/keychain.h>

namespace {
    const QString kService = QStringLiteral("Fortal");
    const QString kKey = QStringLiteral("auth_token");
}

TokenManager::TokenManager(QObject* parent) : QObject(parent) {}

void TokenManager::load() {
    auto* job = new QKeychain::ReadPasswordJob(kService, this);
    job->setKey(kKey);

    connect(job, &QKeychain::Job::finished, this, [this, job] {
        switch (job->error()) {
        case QKeychain::NoError:
            emit loaded(job->textData());
            break;
        case QKeychain::EntryNotFound:
            emit loaded({});
            break;
        default:
            qWarning() << "TokenManager: read failed:" << job->errorString();
            emit loaded({});
            break;
        }
    });

    job->start();
}

void TokenManager::save(const QString& token) {
    auto* job = new QKeychain::WritePasswordJob(kService, this);
    job->setKey(kKey);
    job->setTextData(token);

    connect(job, &QKeychain::Job::finished, this, [job] {
        if (job->error() != QKeychain::NoError && job->error() != QKeychain::EntryNotFound)
            qWarning() << "TokenManager: write failed:" << job->errorString();
    });

    job->start();
}

void TokenManager::clear() {
    auto* job = new QKeychain::DeletePasswordJob(kService, this);
    job->setKey(kKey);

    connect(job, &QKeychain::Job::finished, this, [job] {
        if (job->error() != QKeychain::NoError)
            qWarning() << "TokenManager: clear failed:" << job->errorString();
    });

    job->start();
}