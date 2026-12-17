package org.frameworkset.rocketmq.metrics;
/**
 * Copyright 2026 bboss
 * <p>
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 * <p>
 * http://www.apache.org/licenses/LICENSE-2.0
 * <p>
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

/**
 *
 * @author biaoping.yin
 * @Date 2026/12/17
 */
public class MetricsUtil {
	public static String formatDuration(long millis) {
		long days = millis / (24 * 3600 * 1000L);
		long hours = millis % (24 * 3600 * 1000L) / (3600 * 1000L);
		long minutes = millis % (3600 * 1000L) / (60 * 1000L);
		long seconds = millis % (60 * 1000L) / 1000L;
		long ms = millis % 1000L;
		return String.format("%dd %02dh %02dm %02ds %03dms", days, hours, minutes, seconds, ms);
	}
}
