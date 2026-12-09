/**
 * 告警管理模块集成测试包
 * 
 * <p>包含告警管理模块的集成测试，测试多个服务之间的协作和完整业务流程。</p>
 * <p>告警的状态流转、五分钟合并和关闭原因由告警目录上的业务操作负责，测试在动态数据管理。</p>
 * 
 * <h3>测试类</h3>
 * <ul>
 *   <li>{@link cn.cheers.x.alarm.service.integration.AlarmLinkageIntegrationTest} - 告警联动集成测试</li>
 * </ul>
 * 
 * <h3>覆盖需求</h3>
 * <ul>
 *   <li>FR-011：联动控制</li>
 * </ul>
 * 
 * <h3>覆盖业务规则</h3>
 * <ul>
 *   <li>BR-BIZ-004：消防设施控制优先</li>
 *   <li>BR-BIZ-005：联动重试机制</li>
 *   <li>BR-BIZ-006：人工介入标记</li>
 *   <li>BR-BIZ-009：联动控制审计日志</li>
 * </ul>
 *
 * @author 告警管理模块
 */
package cn.cheers.x.alarm.service.integration;
