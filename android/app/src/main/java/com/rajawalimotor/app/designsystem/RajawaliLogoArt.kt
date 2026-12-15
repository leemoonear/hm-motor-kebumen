package com.rajawalimotor.app.designsystem

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min

/**
 * NEW RAJAWALI MOTOR logo as pure vector art, traced from the official
 * 2172x724 artwork (same geometry/aspect as the old PNG, so the tagline
 * lockup offsets still line up). It is drawn on a Canvas, so it stays sharp
 * at every size and the glow is animated in the draw phase only (no
 * recomposition). The glow is built from stacked strokes instead of
 * Modifier.blur, which is a no-op below Android 12 and used to render as a
 * solid block on those devices.
 */
private const val LOGO_W = 2172f
private const val LOGO_H = 724f

private const val EAGLE_D = "M337.8 501.9C338.6 472.2 333.2 447.5 320.2 421.5C292.6 366.0 227.3 318.7 159.5 305.1C102.2 293.5 55.5 303.7 34.5 332.5L29.6 339.3L26.7 332.9C12.2 300.5 19.9 266.5 46.2 246.2C64.4 232.3 91.0 225.6 126.0 226.2L145.0 226.5L145.0 218.4C145.0 194.1 159.9 176.5 188.4 167.0C202.0 162.5 213.5 160.9 234.0 160.3C264.9 159.4 283.8 161.4 350.0 172.5C395.9 180.2 419.1 182.5 442.8 181.7C470.4 180.8 485.0 176.0 497.6 163.5C506.2 155.0 509.1 148.6 509.8 136.8C510.0 132.5 510.5 129.0 511.0 129.0C512.3 129.0 527.6 144.4 530.7 149.0C547.4 173.6 548.6 202.5 534.0 227.2C531.7 231.0 527.0 237.2 523.5 240.8L517.3 247.4L524.7 255.9C566.8 304.1 572.7 372.5 539.0 422.5C531.3 433.9 531.4 433.9 530.6 419.5C528.7 383.5 516.0 355.6 489.9 330.5C477.8 318.9 454.9 303.0 450.2 303.0C449.5 303.0 452.4 307.6 456.5 313.3C492.0 362.3 485.2 430.8 440.1 478.2C435.5 483.1 431.6 486.9 431.5 486.8C431.4 486.6 431.9 482.2 432.6 477.0C434.0 465.9 433.0 445.4 430.4 432.6C423.8 400.0 404.2 371.6 374.6 351.8C366.1 346.0 346.9 335.8 346.2 336.5C346.0 336.7 347.6 339.2 349.8 342.2C365.3 363.1 373.6 384.3 376.1 409.3C379.6 444.4 365.8 485.9 341.2 513.9L337.3 518.3L337.8 501.9ZM261.0 230.3C272.3 224.7 284.9 219.0 289.0 217.4C293.1 215.9 296.9 214.2 297.5 213.7C298.8 212.5 244.4 213.5 230.0 215.0C211.4 216.9 181.0 223.0 181.0 224.9C181.0 225.3 183.8 226.5 187.2 227.7C190.7 228.9 197.3 231.3 202.0 233.1C231.1 244.1 233.2 244.0 261.0 230.3Z"
private const val LINES_D = "M903.5 296.1C901.5 292.1 900.1 288.5 900.4 288.2C902.2 286.5 1858.6 288.0 1962.5 290.0L1999.5 290.6L1967.5 290.8C1949.9 290.9 1908.5 291.4 1875.5 292.0C1842.5 292.5 1771.8 293.4 1718.5 294.0C1665.2 294.5 1583.2 295.5 1536.5 296.0C1489.8 296.6 1391.2 297.7 1317.5 298.5C1243.8 299.3 1153.3 300.4 1116.5 301.0C1079.7 301.5 1017.5 302.3 978.3 302.6L907.2 303.3L903.5 296.1ZM894.2 276.8C893.7 276.1 891.9 272.7 890.2 269.4L887.1 263.2L890.6 262.7C894.6 262.0 1642.4 262.7 1779.5 263.5C1830.1 263.8 1915.2 264.3 1968.5 264.7C2073.5 265.5 2070.8 266.3 1958.5 267.4C1922.8 267.7 1882.5 268.2 1869.0 268.5C1844.3 269.0 1820.4 269.2 1633.0 271.0C1576.1 271.5 1484.7 272.4 1430.0 273.0C1305.0 274.3 1138.2 275.8 1044.5 276.5C1004.9 276.8 955.1 277.2 933.9 277.5C903.6 277.9 895.0 277.7 894.2 276.8ZM883.7 252.3C881.3 251.9 880.4 250.8 877.9 245.3C876.3 241.7 875.0 238.4 875.0 237.9C875.0 236.8 1934.6 236.9 2036.5 238.0C2071.2 238.3 2094.1 238.7 2087.5 238.8C2080.9 238.9 2049.6 239.5 2018.0 240.0C1931.8 241.5 1745.8 244.1 1623.5 245.5C1597.7 245.8 1539.4 246.5 1494.0 247.0C1415.6 248.0 1337.5 248.7 1086.5 251.0C912.6 252.5 886.7 252.7 883.7 252.3Z"
private const val WING_D = "M283.1 543.4C275.9 509.0 258.5 471.7 237.1 445.0C197.9 396.1 145.3 365.2 81.2 353.6C73.8 352.3 67.6 351.0 67.4 350.7C66.7 350.0 83.7 343.5 91.0 341.6C116.5 335.3 149.4 337.1 176.9 346.1C221.1 360.6 259.1 392.3 278.5 431.0C294.5 462.8 298.2 500.9 289.4 541.0C288.0 547.3 286.5 552.8 286.1 553.3C285.7 553.7 284.4 549.3 283.1 543.4Z"
private const val NEW_D = "M616.3 309.3C613.4 308.9 613.1 308.6 613.5 306.2C613.8 304.7 616.0 291.9 618.5 277.7C622.8 253.5 622.9 251.8 621.5 248.4C620.7 246.4 620.0 244.6 620.0 244.4C620.0 244.2 624.7 244.0 630.5 244.0L640.9 244.0L651.2 261.5C656.9 271.1 661.8 279.0 662.1 279.0C662.4 279.0 663.9 271.7 665.5 262.8C667.0 253.8 668.5 245.9 668.7 245.2C669.1 244.4 671.8 244.0 677.6 244.0C685.7 244.0 686.0 244.1 686.0 246.2C685.9 247.5 683.5 262.0 680.7 278.5L675.4 308.5L667.5 308.7L659.5 309.0L649.1 291.5C643.4 281.9 638.4 274.0 638.1 274.0C637.7 274.0 636.4 279.7 635.1 286.8C633.9 293.8 632.4 301.9 631.9 304.8L630.9 310.0L625.2 309.8C622.1 309.8 618.1 309.5 616.3 309.3ZM685.0 308.1C685.0 306.6 693.0 259.8 695.1 249.2L696.1 244.0L721.1 244.0L746.0 244.0L745.4 248.2C743.8 258.3 745.3 257.4 728.2 258.1C719.8 258.4 712.6 259.1 712.1 259.6C711.6 260.1 711.0 262.4 710.6 264.8L710.0 269.0L723.6 269.0L737.3 269.0L736.6 274.6C736.2 277.7 735.7 280.7 735.4 281.1C735.1 281.6 729.1 282.0 722.1 282.0C707.5 282.0 707.4 282.1 706.9 289.5L706.5 294.5L722.2 294.8C740.1 295.1 739.0 294.4 736.9 304.0L735.8 309.0L713.4 309.2C701.1 309.3 689.6 309.4 688.0 309.5C685.9 309.6 685.0 309.2 685.0 308.1ZM763.8 309.3C761.1 309.1 759.0 308.6 759.0 308.2C759.0 306.7 751.1 250.4 750.4 247.2L749.8 244.0L759.4 244.0C765.9 244.0 769.0 244.4 769.0 245.1C769.0 247.8 773.2 281.5 773.6 281.9C773.8 282.1 777.4 275.2 781.6 266.6L789.3 250.9L796.4 251.2L803.5 251.5L804.6 258.0C805.3 261.6 806.3 268.4 807.0 273.2C807.7 278.1 808.5 282.0 809.0 282.0C809.4 282.0 812.3 275.8 815.5 268.2C818.6 260.7 822.2 252.1 823.5 249.2L825.9 244.0L835.6 244.0C842.9 244.0 845.1 244.3 844.7 245.2C844.5 245.9 842.0 251.2 839.4 256.9C836.7 262.7 830.2 276.6 824.9 287.9L815.3 308.5L806.3 308.8C795.7 309.1 796.9 310.8 794.4 292.1C792.3 275.3 792.4 275.5 788.6 284.0C780.7 301.7 776.9 309.0 775.6 309.0C774.9 309.0 773.0 309.2 771.4 309.4C769.8 309.5 766.4 309.5 763.8 309.3Z"
private const val TEXT_D = "M1709.0 453.1C1694.1 449.9 1681.2 440.9 1675.1 429.5L1672.5 424.5L1672.5 394.5L1672.5 364.5L1675.9 358.2C1684.6 342.2 1701.5 334.1 1726.3 334.0C1750.6 334.0 1769.0 343.0 1776.7 358.9L1779.5 364.5L1779.5 394.0L1779.5 423.5L1776.9 429.0C1767.4 449.4 1739.0 459.4 1709.0 453.1ZM1937.3 453.9C1920.9 451.2 1906.7 441.2 1900.7 428.2C1898.6 423.7 1898.5 422.2 1898.5 394.5L1898.5 365.5L1901.1 359.9C1903.9 354.0 1913.1 344.0 1918.4 341.3C1936.7 331.8 1965.3 331.5 1984.5 340.5C1991.8 344.0 1999.4 351.8 2003.3 360.0L2006.5 366.5L2006.8 390.5C2007.3 423.9 2005.5 430.8 1993.6 441.8C1981.7 452.6 1959.0 457.5 1937.3 453.9ZM606.6 452.2C606.3 451.9 606.0 427.8 606.0 398.7L606.0 345.7L603.0 340.3L600.0 335.0L639.8 335.0C664.3 335.0 681.9 335.4 685.6 336.1C704.6 339.6 715.5 352.9 715.3 372.5C715.2 387.8 709.3 398.5 697.5 404.6C694.5 406.2 692.0 408.0 692.0 408.6C692.0 409.1 693.6 412.3 695.6 415.6C701.5 425.1 717.0 451.9 717.0 452.5C717.0 452.8 708.9 453.0 699.0 453.0L681.0 453.0L670.4 436.8C664.6 427.8 657.4 416.5 654.4 411.6L648.9 402.8L651.7 395.9L654.5 389.0L662.0 389.0C674.0 389.0 680.5 384.3 680.5 375.6C680.5 364.8 675.4 362.0 655.6 362.0L641.0 362.0L641.0 405.2C641.0 429.0 640.7 449.5 640.4 450.8C639.8 453.1 639.6 453.1 623.5 452.9C614.5 452.9 606.9 452.6 606.6 452.2ZM722.0 452.2C722.0 451.8 725.4 442.5 729.6 431.5C733.8 420.5 738.4 407.9 740.0 403.5C741.5 399.1 744.9 390.1 747.5 383.5C750.1 376.9 753.4 367.9 755.0 363.5C756.5 359.1 758.5 353.6 759.5 351.3C761.2 347.1 761.1 347.0 758.6 341.4C757.2 338.3 756.0 335.6 756.0 335.4C756.0 335.2 766.5 335.0 779.2 335.0L802.5 335.0L809.2 353.3C812.8 363.3 819.7 382.1 824.5 395.0C829.3 407.9 834.9 423.4 837.0 429.5C839.1 435.6 841.7 442.9 842.9 445.8C844.0 448.7 845.0 451.5 845.0 452.1C845.0 452.7 838.6 452.9 827.8 452.8L810.6 452.5L800.7 426.5C795.3 412.2 789.6 397.0 787.9 392.6C786.3 388.3 784.6 384.1 784.2 383.3C783.3 381.7 783.4 381.4 769.0 419.5C764.0 432.7 759.1 445.5 758.1 448.0L756.4 452.5L739.2 452.8C729.7 452.9 722.0 452.7 722.0 452.2ZM855.2 450.9C853.8 447.4 847.2 424.1 846.5 420.3C845.8 416.6 845.2 416.5 855.5 421.6C861.0 424.3 862.4 424.5 872.2 424.5C882.4 424.5 883.0 424.4 887.2 421.5C894.6 416.2 894.5 416.7 894.4 378.9L894.4 345.3L891.7 340.7C890.2 338.2 889.0 335.9 889.0 335.6C889.0 335.3 898.0 335.0 909.0 335.0L929.0 335.0L929.0 374.8C929.0 423.3 928.2 427.4 917.1 438.7C907.0 449.0 897.7 452.0 873.3 452.7L856.1 453.3L855.2 450.9ZM931.0 452.7C931.0 452.6 934.4 443.5 938.6 432.5C942.8 421.5 948.1 407.1 950.5 400.5C952.9 393.9 956.7 383.8 959.0 378.0C964.8 363.2 970.0 348.4 970.0 346.5C970.0 345.6 968.9 342.7 967.5 339.9L964.9 335.0L988.7 335.2L1012.4 335.5L1016.1 345.5C1018.1 351.0 1022.3 362.5 1025.4 371.0C1028.5 379.5 1033.2 392.4 1036.0 399.5C1043.2 418.6 1053.7 448.2 1054.2 450.5C1054.5 452.4 1053.9 452.5 1037.6 452.5L1020.6 452.5L1016.9 443.0C1014.8 437.8 1009.4 423.8 1005.0 412.0C994.9 385.1 993.4 381.5 992.7 382.7C992.1 383.7 973.9 431.1 968.8 444.8L965.8 453.0L948.4 453.0C938.8 453.0 931.0 452.9 931.0 452.7ZM1075.1 451.2C1074.6 450.3 1073.8 447.9 1073.2 446.0C1072.7 444.1 1069.5 433.5 1066.2 422.5C1062.9 411.5 1059.4 399.6 1058.5 396.0C1057.6 392.4 1054.9 383.4 1052.5 376.0C1050.1 368.6 1046.8 357.8 1045.1 352.0C1043.5 346.2 1041.7 340.2 1041.1 338.7C1040.5 337.1 1040.0 335.7 1040.0 335.4C1040.0 335.2 1047.9 335.0 1057.5 335.0L1074.9 335.0L1076.9 341.8C1078.0 345.5 1080.3 353.0 1081.9 358.5C1083.5 364.0 1086.9 375.2 1089.4 383.4C1091.9 391.6 1094.0 398.5 1094.0 398.7C1094.0 398.8 1094.4 399.0 1094.8 399.0C1095.7 399.0 1096.6 396.9 1103.0 378.8L1107.9 365.1L1106.3 360.5C1105.5 358.0 1105.1 355.6 1105.5 355.2C1105.9 354.8 1112.0 354.5 1119.2 354.5L1132.2 354.5L1139.6 375.5C1143.7 387.1 1147.3 397.2 1147.6 398.0C1148.0 399.2 1148.5 398.9 1149.5 397.0C1150.6 394.8 1159.1 367.7 1165.7 345.0C1167.0 340.3 1168.5 336.2 1168.9 335.7C1169.3 335.3 1177.3 335.1 1186.7 335.2L1203.7 335.5L1198.7 352.0C1196.0 361.1 1192.8 371.9 1191.5 376.0C1190.2 380.1 1185.6 395.6 1181.1 410.5C1176.6 425.4 1171.8 441.0 1170.4 445.2L1167.8 453.0L1152.5 453.0C1141.5 453.0 1137.0 452.7 1136.3 451.8C1135.8 451.1 1132.7 443.3 1129.5 434.5C1126.3 425.7 1123.1 417.4 1122.5 416.1C1121.1 413.4 1121.9 411.8 1111.4 440.2L1106.7 453.0L1091.4 453.0C1077.8 453.0 1076.0 452.8 1075.1 451.2ZM1188.0 452.6C1188.0 452.1 1211.1 390.5 1216.0 378.0C1218.3 372.2 1221.7 362.7 1223.7 356.9L1227.2 346.3L1224.9 341.4C1223.6 338.7 1222.4 336.2 1222.2 335.8C1222.0 335.3 1232.4 335.0 1245.3 335.0L1268.8 335.0L1271.3 342.2C1272.7 346.2 1276.2 355.6 1279.0 363.0C1284.7 377.9 1288.9 389.3 1302.1 426.4C1307.0 440.1 1311.0 451.7 1311.0 452.2C1311.0 452.7 1303.3 452.9 1293.9 452.8L1276.8 452.5L1272.8 441.5C1264.6 419.1 1250.9 383.5 1250.2 382.8C1249.7 382.3 1247.9 386.2 1246.0 391.3C1244.2 396.3 1240.3 406.6 1237.4 414.0C1234.6 421.4 1230.3 432.7 1227.9 439.0C1225.6 445.3 1223.2 451.1 1222.7 451.8C1221.8 452.9 1188.0 453.7 1188.0 452.6ZM1321.0 451.8C1321.0 451.1 1320.7 427.1 1320.4 398.5L1319.9 346.5L1317.0 340.8L1314.1 335.0L1334.6 335.0L1355.0 335.0L1355.0 380.0L1355.0 425.0L1378.8 425.0L1402.5 425.0L1406.4 422.4C1410.8 419.4 1410.9 419.5 1414.1 427.5C1415.3 430.8 1418.1 437.7 1420.2 442.9C1422.3 448.0 1424.0 452.4 1424.0 452.6C1424.0 453.8 1321.0 452.9 1321.0 451.8ZM1432.8 408.2C1432.6 383.6 1432.5 361.2 1432.4 358.5C1432.3 355.8 1432.2 351.9 1432.1 349.9C1432.0 347.8 1430.6 344.1 1428.6 340.7L1425.1 335.0L1446.1 335.0L1467.0 335.0L1467.0 394.0L1467.0 453.0L1450.0 453.0L1433.0 453.0L1432.8 408.2ZM1515.8 399.7L1515.5 346.4L1512.9 341.3L1510.2 336.2L1513.2 335.6C1514.9 335.3 1522.4 335.0 1530.0 335.0L1543.7 335.0L1549.1 340.8C1552.1 343.9 1560.6 353.4 1568.0 361.9C1575.4 370.4 1582.9 378.9 1584.5 380.8L1587.5 384.2L1596.5 374.4C1601.5 369.1 1607.5 362.3 1610.0 359.4C1612.5 356.5 1618.3 349.8 1622.9 344.5L1631.2 334.9L1644.9 335.2L1658.5 335.5L1658.8 394.2L1659.0 453.0L1642.0 453.0L1625.0 453.0L1624.8 420.3L1624.5 387.6L1611.8 402.0C1604.8 410.0 1596.5 419.3 1593.3 422.8L1587.5 429.1L1577.5 417.8C1572.0 411.6 1563.9 402.5 1559.5 397.7L1551.5 388.9L1550.9 395.7C1550.5 399.4 1550.2 413.9 1550.1 427.8L1550.0 453.0L1533.0 453.0L1516.1 453.0L1515.8 399.7ZM1821.0 408.0L1821.0 363.0L1805.1 363.0L1789.3 363.0L1784.3 349.8L1779.3 336.5L1782.4 336.0C1787.6 335.1 1895.4 334.9 1896.7 335.8C1898.1 336.7 1897.1 339.9 1890.6 354.5L1887.1 362.5L1871.6 362.8L1856.0 363.1L1855.9 406.5C1855.8 430.4 1855.7 450.6 1855.6 451.2C1855.5 452.2 1851.2 452.6 1838.2 452.8L1821.0 453.0L1821.0 408.0ZM2019.0 400.2L2019.0 347.4L2015.5 341.6C2013.6 338.4 2012.0 335.6 2012.0 335.4C2012.0 334.5 2087.5 335.1 2094.7 336.0C2116.4 338.9 2128.5 352.2 2128.4 373.0C2128.2 387.8 2122.4 398.2 2110.4 405.1C2107.4 406.8 2105.0 408.4 2105.0 408.7C2105.0 409.2 2108.4 414.9 2123.8 440.2C2127.8 446.7 2131.0 452.2 2131.0 452.5C2131.0 452.8 2122.7 453.0 2112.5 453.0L2094.0 453.0L2091.3 448.8C2089.9 446.4 2083.6 436.8 2077.5 427.5C2071.4 418.1 2065.3 408.6 2064.0 406.4L2061.7 402.4L2064.3 396.0L2066.9 389.5L2075.7 389.0C2081.8 388.6 2085.4 387.9 2087.3 386.7C2093.6 382.6 2095.6 374.7 2091.8 369.0C2087.8 363.0 2084.4 362.0 2068.4 362.0L2054.2 362.0L2053.5 375.5C2053.1 383.0 2052.9 395.5 2053.1 403.3C2053.3 411.1 2053.4 425.5 2053.2 435.2L2053.0 453.0L2036.0 453.0L2019.0 453.0L2019.0 400.2ZM1737.5 424.5C1745.5 420.5 1746.0 418.7 1746.0 394.2C1746.0 374.7 1745.8 372.5 1744.0 369.6C1737.9 359.6 1716.9 358.7 1708.5 368.0C1706.6 370.1 1706.5 371.8 1706.2 393.5L1705.9 416.8L1709.1 420.4C1714.7 426.9 1728.6 428.8 1737.5 424.5ZM1963.6 424.5C1971.8 420.4 1972.0 419.7 1972.0 393.6L1972.0 371.1L1969.0 367.6C1961.1 358.6 1939.8 359.7 1934.0 369.3C1931.4 373.5 1931.0 413.1 1933.4 417.8C1938.0 426.6 1952.8 429.9 1963.6 424.5Z"

private val LogoRed = Color(0xFFF5010E)
private val LogoBlue = Color(0xFF0053AF)
private val GlowRed = Color(0xFFFF2438)
private val GlowBlue = Color(0xFF2B8CFF)
private val LiftRed = Color(0xFFFF6A76)
private val LiftBlue = Color(0xFF3C95FF)

private class LogoShapes {
    private fun parse(d: String): Path = PathParser().parsePathString(d).toPath()
    val eagle = parse(EAGLE_D)
    val lines = parse(LINES_D)
    val wing = parse(WING_D)
    val newWord = parse(NEW_D)
    val text = parse(TEXT_D)
    val redGlow = Path().apply { addPath(eagle); addPath(lines) }
    val blueGlow = Path().apply { addPath(wing); addPath(newWord) }
    val all = Path().apply {
        addPath(eagle); addPath(lines); addPath(wing); addPath(newWord); addPath(text)
    }
}

// (stroke width in logo units, alpha) from widest/faintest to tightest.
private val GlowLayers = listOf(96f to 0.045f, 64f to 0.07f, 38f to 0.11f, 18f to 0.16f)

private fun DrawScope.drawGlow(path: Path, color: Color, strength: Float) {
    if (strength <= 0.01f) return
    for ((width, alpha) in GlowLayers) {
        drawPath(
            path = path,
            color = color.copy(alpha = (alpha * strength).coerceIn(0f, 1f)),
            style = Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
internal fun RajawaliLogoArt(
    modifier: Modifier = Modifier,
    textColor: Color,
    animate: Boolean
) {
    val shapes = remember { LogoShapes() }
    val pulseState: State<Float>
    val sheenState: State<Float>
    if (animate) {
        val transition = rememberInfiniteTransition(label = "rajawali-logo")
        pulseState = transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(3600, easing = LinearEasing), RepeatMode.Restart),
            label = "logo-glow-phase"
        )
        sheenState = transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = keyframes {
                    durationMillis = 4800
                    0f at 0
                    1f at 2640
                    1f at 4800
                },
                repeatMode = RepeatMode.Restart
            ),
            label = "logo-sheen"
        )
    } else {
        pulseState = remember { mutableStateOf(0f) }
        sheenState = remember { mutableStateOf(0f) }
    }
    Canvas(
        modifier = modifier.semantics { contentDescription = "NEW RAJAWALI MOTOR" }
    ) {
        val fit = min(size.width / LOGO_W, size.height / LOGO_H)
        val dx = (size.width - LOGO_W * fit) / 2f
        val dy = (size.height - LOGO_H * fit) / 2f
        // 0..1..0 smooth breathing; static logos (animate = false) get a
        // calm constant glow so they still read as the same brand mark.
        val pulse = if (animate) 0.5f - 0.5f * cos(2f * PI.toFloat() * pulseState.value) else 0.35f
        withTransform({
            translate(dx, dy)
            scale(fit, fit, pivot = Offset.Zero)
        }) {
            drawGlow(shapes.redGlow, GlowRed, pulse)
            drawGlow(shapes.blueGlow, GlowBlue, pulse)

            drawPath(shapes.eagle, LogoRed, style = Fill)
            drawPath(shapes.lines, LogoRed, style = Fill)
            drawPath(shapes.wing, LogoBlue, style = Fill)
            drawPath(shapes.newWord, LogoBlue, style = Fill)
            drawPath(shapes.text, textColor, style = Fill)

            // Colour "lift": the coloured parts brighten at the glow peak.
            val lift = 0.5f * pulse
            if (lift > 0.01f) {
                drawPath(shapes.eagle, LiftRed.copy(alpha = lift), style = Fill)
                drawPath(shapes.lines, LiftRed.copy(alpha = lift), style = Fill)
                drawPath(shapes.wing, LiftBlue.copy(alpha = lift), style = Fill)
                drawPath(shapes.newWord, LiftBlue.copy(alpha = lift), style = Fill)
            }

            if (animate) {
                // Sheen band, confined to the artwork by clipping to its shapes.
                val bandWidth = 1100f
                val bandX = sheenState.value * (LOGO_W + bandWidth) - bandWidth
                clipPath(shapes.all) {
                    rotate(-16f, pivot = Offset(LOGO_W / 2f, LOGO_H / 2f)) {
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.5f),
                                    Color.Transparent
                                ),
                                startX = bandX,
                                endX = bandX + bandWidth
                            ),
                            topLeft = Offset(bandX, -400f),
                            size = Size(bandWidth, LOGO_H + 800f)
                        )
                    }
                }
            }
        }
    }
}
