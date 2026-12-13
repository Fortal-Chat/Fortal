#pragma once

#include <QObject>
#include <QString>

class TokenManager : public QObject {
    Q_OBJECT

public:
    explicit TokenManager(QObject* parent = nullptr);

    void save(const QString& token);
    void load();
    void clear();

signals:
    void loaded(const QString& token);
};
