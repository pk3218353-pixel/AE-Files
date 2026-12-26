package com.aefiles.es.feature.networkclient.domain.model

enum class NetworkProtocol(
    val displayName: String,
    val defaultPort: Int,
    val uriScheme: String
) {
    SMB("SMB / CIFS (Windows Share)", 445, "smb"),
    FTP("FTP (File Transfer Protocol)", 21, "ftp"),
    WEBDAV("WebDAV (HTTP / HTTPS)", 80, "webdav"),
    SFTP("SFTP (SSH File Transfer)", 22, "sftp")
}
