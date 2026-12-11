package com.kriztech.scan.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

object AppIcons {
    val ScanLogo: ImageVector by lazy {
        icon("ScanLogo",
            "M4,7V5c0,-0.55 0.45,-1 1,-1h2V2H5C3.34,2 2,3.34 2,5v2H4zM4,17H2v2c0,1.66 1.34,3 3,3h2v-2H5c-0.55,0 -1,-0.45 -1,-1V17zM19,2h-2v2h2c0.55,0 1,0.45 1,1v2h2V5C22,3.34 20.66,2 19,2zM20,19c0,0.55 -0.45,1 -1,1h-2v2h2c1.66,0 3,-1.34 3,-3v-2h-2V19zM6,11h12v2H6V11zM8,7h8v2H8V7zM8,15h8v2H8V15z")
    }
    val ShieldCheck: ImageVector by lazy {
        icon("ShieldCheck",
            "M12,1L3,5v6c0,5.55 3.84,10.74 9,12 5.16,-1.26 9,-6.45 9,-12V5L12,1zM10,17l-4,-4 1.41,-1.41L10,14.17l6.59,-6.59L18,9 10,17z")
    }
    val SmartScan: ImageVector by lazy {
        icon("SmartScan",
            "M3,7V5c0,-1.1 0.9,-2 2,-2h2v2H5v2H3zM5,19h2v2H5c-1.1,0 -2,-0.9 -2,-2v-2h2V19zM19,3c1.1,0 2,0.9 2,2v2h-2V5h-2V3H19zM21,17v2c0,1.1 -0.9,2 -2,2h-2v-2h2v-2H21zM9.5,8.5L10.33,7.5h3.34l0.83,1H16c0.83,0 1.5,0.67 1.5,1.5v5c0,0.83 -0.67,1.5 -1.5,1.5H8c-0.83,0 -1.5,-0.67 -1.5,-1.5v-5c0,-0.83 0.67,-1.5 1.5,-1.5H9.5zM12,15c1.38,0 2.5,-1.12 2.5,-2.5S13.38,10 12,10s-2.5,1.12 -2.5,2.5S10.62,15 12,15z")
    }
    val IdCard: ImageVector by lazy {
        icon("IdCard",
            "M20,4H4C2.9,4 2,4.9 2,6v12c0,1.1 0.9,2 2,2h16c1.1,0 2,-0.9 2,-2V6C22,4.9 21.1,4 20,4zM20,18H4V6h16V18zM9,12c1.1,0 2,-0.9 2,-2s-0.9,-2 -2,-2 -2,0.9 -2,2 0.9,2 2,2zM5.5,16h7c0,-1.5 -2.33,-2.25 -3.5,-2.25S5.5,14.5 5.5,16zM14,9h4v1.5h-4V9zM14,12h4v1.5h-4V12zM14,15h3v1.5h-3V15z")
    }
    val BatchScan: ImageVector by lazy {
        icon("BatchScan",
            "M16,1H4C2.9,1 2,1.9 2,3v14h2V3h12V1zM19,5H8C6.9,5 6,5.9 6,7v14c0,1.1 0.9,2 2,2h11c1.1,0 2,-0.9 2,-2V7C21,5.9 20.1,5 19,5zM19,21H8V7h11V21zM10,10h7v2h-7V10zM10,14h7v2h-7V14z")
    }
    val PdfDoc: ImageVector by lazy {
        icon("PdfDoc",
            "M14,2H6C4.9,2 4,2.9 4,4v16c0,1.1 0.9,2 2,2h12c1.1,0 2,-0.9 2,-2V8L14,2zM18,20H6V4h7v5h5V20zM8,13h8v1.5H8V13zM8,16h6v1.5H8V16zM8,10h3v1.5H8V10z")
    }
    val Camera: ImageVector by lazy {
        icon("Camera",
            "M9,2L7.17,4H4C2.9,4 2,4.9 2,6v12c0,1.1 0.9,2 2,2h16c1.1,0 2,-0.9 2,-2V6c0,-1.1 -0.9,-2 -2,-2h-3.17L15,2H9zM12,17c-2.76,0 -5,-2.24 -5,-5s2.24,-5 5,-5 5,2.24 5,5 -2.24,5 -5,5z")
    }
    val Gallery: ImageVector by lazy {
        icon("Gallery",
            "M21,19V5c0,-1.1 -0.9,-2 -2,-2H5C3.9,3 3,3.9 3,5v14c0,1.1 0.9,2 2,2h14c1.1,0 2,-0.9 2,-2zM8.5,13.5l2.5,3.01L14.5,12l4.5,6H5l3.5,-4.5z")
    }
    val Watermark: ImageVector by lazy {
        icon("Watermark",
            "M12,2C9.79,2 8,3.79 8,6c0,1.48 0.81,2.75 2,3.45V12H6c-1.1,0 -2,0.9 -2,2v3h16v-3c0,-1.1 -0.9,-2 -2,-2h-4V9.45c1.19,-0.7 2,-1.97 2,-3.45C16,3.79 14.21,2 12,2zM4,19h16v2H4V19z")
    }
    val SignStamp: ImageVector by lazy {
        icon("SignStamp",
            "M3,17.25V21h3.75L17.81,9.94l-3.75,-3.75L3,17.25zM20.71,7.04c0.39,-0.39 0.39,-1.02 0,-1.41l-2.34,-2.34c-0.39,-0.39 -1.02,-0.39 -1.41,0l-1.83,1.83 3.75,3.75 1.83,-1.83zM2,22h20v-1.5H2V22z")
    }
    val Ocr: ImageVector by lazy {
        icon("Ocr",
            "M3,7V5c0,-1.1 0.9,-2 2,-2h2v2H5v2H3zM5,19h2v2H5c-1.1,0 -2,-0.9 -2,-2v-2h2V19zM19,3c1.1,0 2,0.9 2,2v2h-2V5h-2V3H19zM21,17v2c0,1.1 -0.9,2 -2,2h-2v-2h2v-2H21zM7,8h10v2h-4v7h-2v-7H7V8z")
    }
    val Crop: ImageVector by lazy {
        icon("Crop",
            "M17,15h2V7c0,-1.1 -0.9,-2 -2,-2H9v2h8v8zM7,17V1H5v4H1v2h4v10c0,1.1 0.9,2 2,2h10v4h2v-4h4v-2H7z")
    }
    val FlashOn: ImageVector by lazy {
        icon("FlashOn",
            "M7,2v11h3v9l7,-12h-4l4,-8z")
    }
    val FlashOff: ImageVector by lazy {
        icon("FlashOff",
            "M3.27,3L2,4.27l5,5V13h3v9l3.58,-6.14L17.73,20 19,18.73 3.27,3zM17,10h-4l4,-8H7v2.18l8.46,8.46L17,10z")
    }
    val Tune: ImageVector by lazy {
        icon("Tune",
            "M3,17v2h6v-2H3zM3,5v2h10V5H3zM13,21v-2h8v-2h-8v-2h-2v6h2zM7,9v2H3v2h4v2h2V9H7zM21,13v-2H11v2h10zM15,9h2V7h4V5h-4V3h-2v6z")
    }
    val FilterSpark: ImageVector by lazy {
        icon("FilterSpark",
            "M19,3H5C3.9,3 3,3.9 3,5v14c0,1.1 0.9,2 2,2h14c1.1,0 2,-0.9 2,-2V5C21,3.9 20.1,3 19,3zM12,18c-3.31,0 -6,-2.69 -6,-6s2.69,-6 6,-6v12z")
    }
    val Undo: ImageVector by lazy {
        icon("Undo",
            "M12.5,8c-2.65,0 -5.05,0.99 -6.9,2.6L2,7v9h9l-3.62,-3.62c1.39,-1.16 3.16,-1.88 5.12,-1.88 3.54,0 6.55,2.31 7.6,5.5l2.37,-0.78C21.08,11.03 17.15,8 12.5,8z")
    }
    val Redo: ImageVector by lazy {
        icon("Redo",
            "M18.4,10.6C16.55,8.99 14.15,8 11.5,8c-4.65,0 -8.58,3.03 -9.96,7.22L3.9,16c1.05,-3.19 4.05,-5.5 7.6,-5.5 1.95,0 3.73,0.72 5.12,1.88L13,16h9V7L18.4,10.6z")
    }
    val Reorder: ImageVector by lazy {
        icon("Reorder",
            "M4,6h6v6H4V6zM14,6h6v6h-6V6zM4,14h6v6H4V14zM14,14h6v6h-6V14z")
    }
    val Tools: ImageVector by lazy {
        icon("Tools",
            "M22.7,19l-9.1,-9.1c0.9,-2.3 0.4,-5 -1.5,-6.9 -2,-2 -5,-2.4 -7.4,-1.3L9,6 6,9 1.6,4.7C0.4,7.1 0.9,10.1 2.9,12.1c1.9,1.9 4.6,2.4 6.9,1.5l9.1,9.1c0.4,0.4 1,0.4 1.4,0l2.3,-2.3c0.5,-0.4 0.5,-1.1 0.1,-1.4z")
    }
    val Folder: ImageVector by lazy {
        icon("Folder",
            "M10,4H4C2.9,4 2.01,4.9 2.01,6L2,18c0,1.1 0.9,2 2,2h16c1.1,0 2,-0.9 2,-2V8c0,-1.1 -0.9,-2 -2,-2h-8L10,4z")
    }
    val Mic: ImageVector by lazy {
        icon("Mic",
            "M12,14c1.66,0 3,-1.34 3,-3V5c0,-1.66 -1.34,-3 -3,-3S9,3.34 9,5v6C9,12.66 10.34,14 12,14zM17.3,11c0,3 -2.54,5.1 -5.3,5.1S6.7,14 6.7,11H5c0,3.41 2.72,6.23 6,6.72V21h2v-3.28c3.28,-0.49 6,-3.31 6,-6.72H17.3z")
    }
    val Book: ImageVector by lazy {
        icon("Book",
            "M21,5c-1.11,-0.35 -2.33,-0.5 -3.5,-0.5 -1.95,0 -4.05,0.4 -5.5,1.5 -1.45,-1.1 -3.55,-1.5 -5.5,-1.5S2.45,4.9 1,6v14.65c0,0.25 0.25,0.5 0.5,0.5 0.1,0 0.15,-0.05 0.25,-0.05C3.1,20.45 5.05,20 6.5,20c1.95,0 4.05,0.4 5.5,1.5 1.35,-0.85 3.8,-1.5 5.5,-1.5 1.65,0 3.35,0.3 4.75,1.05 0.1,0.05 0.15,0.05 0.25,0.05 0.25,0 0.5,-0.25 0.5,-0.5V6C22.4,5.55 21.75,5.25 21,5zM21,18.5c-1.1,-0.35 -2.3,-0.5 -3.5,-0.5 -1.7,0 -4.15,0.65 -5.5,1.5V8c1.35,-0.85 3.8,-1.5 5.5,-1.5 1.2,0 2.4,0.15 3.5,0.5V18.5z")
    }
    val QrCode: ImageVector by lazy {
        icon("QrCode",
            "M3,11h8V3H3V11zM5,5h4v4H5V5zM3,21h8v-8H3V21zM5,15h4v4H5V15zM13,3v8h8V3H13zM19,9h-4V5h4V9zM13,13h2v2h-2V13zM15,15h2v2h-2V15zM13,17h2v2h-2V17zM17,13h2v2h-2V13zM19,15h2v2h-2V15zM17,17h2v2h-2V17zM19,19h2v2h-2V19z")
    }
    val Sparkle: ImageVector by lazy {
        icon("Sparkle",
            "M12,2L14.4,9.6L22,12L14.4,14.4L12,22L9.6,14.4L2,12L9.6,9.6L12,2z")
    }
    val Copy: ImageVector by lazy {
        icon("Copy",
            "M16,1H4C2.9,1 2,1.9 2,3v14h2V3h12V1zM19,5H8C6.9,5 6,5.9 6,7v14c0,1.1 0.9,2 2,2h11c1.1,0 2,-0.9 2,-2V7C21,5.9 20.1,5 19,5zM19,21H8V7h11V21z")
    }
    val FolderOutlined: ImageVector by lazy {
        icon("FolderOutlined",
            "M20,6h-8l-2,-2H4C2.9,4 2.01,4.9 2.01,6L2,18c0,1.1 0.9,2 2,2h16c1.1,0 2,-0.9 2,-2V8C22,6.9 21.1,6 20,6zM20,18H4V8h16V18z")
    }
    val ToolsOutlined: ImageVector by lazy {
        icon("ToolsOutlined",
            "M3,5v4h6V5H3zM7,7H5V6.5h2V7zM3,11v4h6v-4H3zM7,13H5v-0.5h2V13zM3,17v4h6v-4H3zM11,5v4h10V5H11zM19,7h-6V6.5h6V7zM11,11v4h10v-4H11zM19,13h-6v-0.5h6V13zM11,17v4h10v-4H11zM19,19h-6v-0.5h6V19z")
    }
    val GridTools: ImageVector by lazy {
        icon("GridTools",
            "M4,4h6c1.1,0 2,0.9 2,2v4c0,1.1 -0.9,2 -2,2H4c-1.1,0 -2,-0.9 -2,-2V6c0,-1.1 0.9,-2 2,-2zM14,4h6c1.1,0 2,0.9 2,2v4c0,1.1 -0.9,2 -2,2h-6c-1.1,0 -2,-0.9 -2,-2V6c0,-1.1 0.9,-2 2,-2zM4,14h6c1.1,0 2,0.9 2,2v4c0,1.1 -0.9,2 -2,2H4c-1.1,0 -2,-0.9 -2,-2v-4c0,-1.1 0.9,-2 2,-2zM14,14h6c1.1,0 2,0.9 2,2v4c0,1.1 -0.9,2 -2,2h-6c-1.1,0 -2,-0.9 -2,-2v-4c0,-1.1 0.9,-2 2,-2z")
    }
    val GridToolsOutlined: ImageVector by lazy {
        icon("GridToolsOutlined",
            "M4,4h6c1.1,0 2,0.9 2,2v4c0,1.1 -0.9,2 -2,2H4c-1.1,0 -2,-0.9 -2,-2V6c0,-1.1 0.9,-2 2,-2zM4,6v4h6V6H4zM14,4h6c1.1,0 2,0.9 2,2v4c0,1.1 -0.9,2 -2,2h-6c-1.1,0 -2,-0.9 -2,-2V6c0,-1.1 0.9,-2 2,-2zM14,6v4h6V6H14zM4,14h6c1.1,0 2,0.9 2,2v4c0,1.1 -0.9,2 -2,2H4c-1.1,0 -2,-0.9 -2,-2v-4c0,-1.1 0.9,-2 2,-2zM4,16v4h6v-4H4zM14,14h6c1.1,0 2,0.9 2,2v4c0,1.1 -0.9,2 -2,2h-6c-1.1,0 -2,-0.9 -2,-2v-4c0,-1.1 0.9,-2 2,-2zM14,16v4h6v-4H14z")
    }
    val Rotate: ImageVector by lazy {
        icon("Rotate",
            "M15.55,5.55L11,1v3.07C7.06,4.56 4,7.92 4,12s3.05,7.44 7,7.93v-2.02c-2.84,-0.48 -5,-2.94 -5,-5.91s2.16,-5.43 5,-5.91V10l4.55,-4.45zM19.93,11c-0.17,-1.39 -0.72,-2.73 -1.62,-3.89l-1.42,1.42c0.54,0.75 0.88,1.6 1.02,2.47h2.02zM13,17.9v2.02c1.39,-0.17 2.74,-0.71 3.9,-1.61l-1.44,-1.44c-0.75,0.54 -1.59,0.89 -2.46,1.03zM16.89,15.48l1.42,1.41c0.9,-1.16 1.45,-2.5 1.62,-3.89h-2.02c-0.14,0.87 -0.48,1.72 -1.02,2.48z")
    }

    private fun icon(name: String, pathData: String): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
            .addPath(PathParser().parsePathString(pathData).toNodes(), fill = SolidColor(Color.Black))
            .build()
}
